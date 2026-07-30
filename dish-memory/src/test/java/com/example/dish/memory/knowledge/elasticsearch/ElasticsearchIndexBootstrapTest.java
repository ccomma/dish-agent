package com.example.dish.memory.knowledge.elasticsearch;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class ElasticsearchIndexBootstrapTest {

    private final ElasticsearchIndexContract contract = new ElasticsearchIndexContract(
            "dish-memory-long-term-template-v1", "dish-memory-long-term-v001-*",
            "dish-memory-long-term-v001-000001", "dish-memory-long-term-read",
            "dish-memory-long-term-write", 1, "hash-embedding", 128, "standard");

    @Test
    void disabledModeShouldNotAccessCluster() {
        BootstrapTransport transport = new BootstrapTransport();

        new ElasticsearchIndexBootstrap(transport, contract, ElasticsearchBootstrapMode.DISABLED).initialize();

        Assertions.assertEquals(0, transport.calls);
    }

    @Test
    void validateModeShouldFailWhenAliasesAreMissing() {
        BootstrapTransport transport = new BootstrapTransport();
        transport.templateExists = true;
        transport.installedTemplate = contract.template();
        transport.indexExists = true;

        IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                () -> new ElasticsearchIndexBootstrap(
                        transport, contract, ElasticsearchBootstrapMode.VALIDATE).initialize());

        Assertions.assertTrue(error.getMessage().contains("read alias"));
    }

    @Test
    void createOrValidateShouldInstallTemplateCreateIndexAndValidateIt() {
        BootstrapTransport transport = new BootstrapTransport();

        new ElasticsearchIndexBootstrap(
                transport, contract, ElasticsearchBootstrapMode.CREATE_OR_VALIDATE).initialize();

        Assertions.assertEquals(contract.template(), transport.installedTemplate);
        Assertions.assertEquals(contract.initialIndexBody(), transport.createdIndexBody);
        Assertions.assertTrue(transport.calls >= 6);
    }

    @Test
    void shouldFailFastWhenEmbeddingDimensionDoesNotMatch() {
        BootstrapTransport transport = new BootstrapTransport();
        transport.templateExists = true;
        transport.indexExists = true;
        transport.installedTemplate = contract.template();
        transport.resourcesCreated = true;
        transport.dimension = 256;

        IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                () -> new ElasticsearchIndexBootstrap(
                        transport, contract, ElasticsearchBootstrapMode.VALIDATE).initialize());

        Assertions.assertTrue(error.getMessage().contains("embedding.dims"));
    }

    @Test
    void shouldRejectUnknownBootstrapMode() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ElasticsearchBootstrapMode.from("auto-create"));
        Assertions.assertEquals(ElasticsearchBootstrapMode.CREATE_OR_VALIDATE,
                ElasticsearchBootstrapMode.from("create-or-validate"));
    }

    @Test
    void shouldFailWhenAliasesDoNotTargetConfiguredPhysicalIndex() {
        BootstrapTransport transport = new BootstrapTransport();
        transport.templateExists = true;
        transport.indexExists = true;
        transport.installedTemplate = contract.template();
        transport.resourcesCreated = true;
        transport.aliasIndex = "dish-memory-long-term-v002-000001";

        IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                () -> new ElasticsearchIndexBootstrap(
                        transport, contract, ElasticsearchBootstrapMode.VALIDATE).initialize());

        Assertions.assertTrue(error.getMessage().contains("physical index"));
    }

    private final class BootstrapTransport implements ElasticsearchTransport {
        private int calls;
        private boolean templateExists;
        private boolean indexExists;
        private boolean resourcesCreated;
        private int dimension = 128;
        private String aliasIndex = contract.physicalIndex();
        private Map<String, Object> installedTemplate;
        private Map<String, Object> createdIndexBody;

        @Override
        public boolean indexTemplateExists(String templateName) {
            calls++;
            return templateExists;
        }

        @Override
        public Map<String, Object> indexTemplate(String templateName) {
            calls++;
            return installedTemplate == null ? Map.of() : installedTemplate;
        }

        @Override
        public void putIndexTemplate(String templateName, Map<String, Object> template) {
            calls++;
            templateExists = true;
            installedTemplate = template;
        }

        @Override
        public boolean indexExists(String index) {
            calls++;
            return indexExists;
        }

        @Override
        public void createIndex(String index, Map<String, Object> body) {
            calls++;
            indexExists = true;
            resourcesCreated = true;
            createdIndexBody = body;
        }

        @Override
        public Map<String, Object> mapping(String indexOrAlias) {
            calls++;
            Map<String, Object> properties = new LinkedHashMap<>(
                    map(contract.mappings().get("properties")));
            properties.put("embedding", Map.of(
                    "type", "dense_vector", "dims", dimension, "index", true,
                    "similarity", "cosine", "index_options", Map.of(
                            "type", "hnsw", "m", 16, "ef_construction", 100)));
            return Map.of(contract.physicalIndex(), Map.of(
                    "mappings", Map.of("dynamic", "strict", "properties", properties),
                    "aliases", Map.of()));
        }

        @Override
        public Map<String, Object> alias(String alias) {
            calls++;
            if (!resourcesCreated) {
                return Map.of();
            }
            Map<String, Object> aliasDefinition = alias.equals(contract.writeAlias())
                    ? Map.of("is_write_index", true) : Map.of();
            return Map.of(aliasIndex, Map.of(
                    "aliases", Map.of(alias, aliasDefinition)));
        }

        @Override
        public Map<String, Object> search(String index, Map<String, Object> body) {
            return Map.of("hits", Map.of("hits", List.of()));
        }

        @SuppressWarnings("unchecked")
        private Map<String, Object> map(Object value) {
            return (Map<String, Object>) value;
        }
    }
}
