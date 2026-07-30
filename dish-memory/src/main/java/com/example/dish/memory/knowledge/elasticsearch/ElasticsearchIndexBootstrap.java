package com.example.dish.memory.knowledge.elasticsearch;

import java.util.Map;

/**
 * Elasticsearch 索引启动编排器。
 *
 * <p>生产默认只校验，演示环境可创建缺失资源；所有运行时读写都由 adapter 通过别名完成。</p>
 */
public final class ElasticsearchIndexBootstrap {

    private final ElasticsearchTransport transport;
    private final ElasticsearchIndexContract contract;
    private final ElasticsearchBootstrapMode mode;

    public ElasticsearchIndexBootstrap(ElasticsearchTransport transport,
                                       ElasticsearchIndexContract contract,
                                       ElasticsearchBootstrapMode mode) {
        this.transport = transport;
        this.contract = contract;
        this.mode = mode;
    }

    /** 按配置模式创建或校验索引资源。 */
    public void initialize() {
        if (mode == ElasticsearchBootstrapMode.DISABLED) {
            return;
        }
        if (mode == ElasticsearchBootstrapMode.CREATE_OR_VALIDATE) {
            createMissingResources();
        }
        validateResources();
    }

    private void createMissingResources() {
        if (!transport.indexTemplateExists(contract.templateName())) {
            transport.putIndexTemplate(contract.templateName(), contract.template());
        }
        if (!transport.indexExists(contract.physicalIndex())) {
            transport.createIndex(contract.physicalIndex(), contract.initialIndexBody());
        }
    }

    private void validateResources() {
        if (!transport.indexTemplateExists(contract.templateName())) {
            fail("index template 不存在: " + contract.templateName());
        }
        validateTemplate(transport.indexTemplate(contract.templateName()));
        Map<String, Object> readAliases = transport.alias(contract.readAlias());
        if (readAliases.isEmpty()) {
            fail("read alias 不存在: " + contract.readAlias());
        }
        validateAliasTarget(contract.readAlias(), readAliases);
        Map<String, Object> writeAliases = transport.alias(contract.writeAlias());
        if (writeAliases.isEmpty()) {
            fail("write alias 不存在: " + contract.writeAlias());
        }
        validateAliasTarget(contract.writeAlias(), writeAliases);
        validateWriteAlias(writeAliases);
        validateMapping(transport.mapping(contract.readAlias()));
    }

    private void validateTemplate(Map<String, Object> template) {
        Map<String, Object> meta = map(template.get("_meta"));
        assertEquals("schemaVersion", contract.schemaVersion(), meta.get("schema_version"));
        assertEquals("embeddingModel", contract.embeddingModel(), meta.get("embedding_model"));
        assertEquals("embeddingDimension", contract.embeddingDimension(), meta.get("embedding_dimension"));
    }

    private void validateWriteAlias(Map<String, Object> response) {
        long writeTargets = response.values().stream()
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .map(index -> map(index.get("aliases")))
                .map(aliases -> map(aliases.get(contract.writeAlias())))
                .filter(definition -> Boolean.TRUE.equals(definition.get("is_write_index")))
                .count();
        if (writeTargets != 1) {
            fail("write alias 必须且只能有一个 is_write_index=true 的目标: " + contract.writeAlias());
        }
    }

    private void validateAliasTarget(String alias, Map<String, Object> response) {
        if (response.size() != 1 || !response.containsKey(contract.physicalIndex())) {
            fail(alias + " 必须指向配置的唯一 physical index: " + contract.physicalIndex()
                    + "，actual=" + response.keySet());
        }
    }

    private void validateMapping(Map<String, Object> response) {
        if (response.isEmpty()) {
            fail("read alias mapping 不存在: " + contract.readAlias());
        }
        Map<String, Object> firstIndex = map(response.values().iterator().next());
        Map<String, Object> mappings = map(firstIndex.get("mappings"));
        if (!"strict".equals(String.valueOf(mappings.get("dynamic")))) {
            fail("mapping.dynamic 必须为 strict");
        }
        Map<String, Object> actualProperties = map(mappings.get("properties"));
        Map<String, Object> expectedProperties = map(contract.mappings().get("properties"));
        for (String field : expectedProperties.keySet()) {
            if (!actualProperties.containsKey(field)) {
                fail("mapping 缺少字段: " + field);
            }
            assertEquals(field + ".type", map(expectedProperties.get(field)).get("type"),
                    map(actualProperties.get(field)).get("type"));
        }
        assertEquals("embedding.dims", contract.embeddingDimension(),
                map(actualProperties.get("embedding")).get("dims"));
    }

    private void assertEquals(String name, Object expected, Object actual) {
        if (expected instanceof Number expectedNumber && actual instanceof Number actualNumber) {
            if (Double.compare(expectedNumber.doubleValue(), actualNumber.doubleValue()) == 0) {
                return;
            }
        } else if (expected != null && expected.equals(actual)) {
            return;
        }
        fail(name + " 不匹配，expected=" + expected + ", actual=" + actual);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        return value instanceof Map<?, ?> ? (Map<String, Object>) value : Map.of();
    }

    private void fail(String message) {
        throw new IllegalStateException("Elasticsearch 索引合同校验失败: " + message);
    }
}
