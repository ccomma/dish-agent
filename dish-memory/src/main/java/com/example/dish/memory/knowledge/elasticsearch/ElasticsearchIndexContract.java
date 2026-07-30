package com.example.dish.memory.knowledge.elasticsearch;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Elasticsearch 长期知识索引合同。
 *
 * <p>集中持有版本化 template、物理索引、读写别名和严格 mapping，避免 bootstrap、
 * 写入 adapter 与部署资产分别维护同一份 schema。</p>
 */
public final class ElasticsearchIndexContract {

    private final String templateName;
    private final String indexPattern;
    private final String physicalIndex;
    private final String readAlias;
    private final String writeAlias;
    private final int schemaVersion;
    private final String embeddingModel;
    private final int embeddingDimension;
    private final String analyzer;

    public ElasticsearchIndexContract(String templateName,
                                      String indexPattern,
                                      String physicalIndex,
                                      String readAlias,
                                      String writeAlias,
                                      int schemaVersion,
                                      String embeddingModel,
                                      int embeddingDimension,
                                      String analyzer) {
        this.templateName = required(templateName, "templateName");
        this.indexPattern = required(indexPattern, "indexPattern");
        this.physicalIndex = required(physicalIndex, "physicalIndex");
        this.readAlias = required(readAlias, "readAlias");
        this.writeAlias = required(writeAlias, "writeAlias");
        if (schemaVersion <= 0 || embeddingDimension <= 0) {
            throw new IllegalArgumentException("schemaVersion 和 embeddingDimension 必须为正数");
        }
        this.schemaVersion = schemaVersion;
        this.embeddingModel = required(embeddingModel, "embeddingModel");
        this.embeddingDimension = embeddingDimension;
        this.analyzer = required(analyzer, "analyzer");
    }

    public Map<String, Object> template() {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("owner", "dish-memory");
        metadata.put("schema_version", schemaVersion);
        metadata.put("embedding_model", embeddingModel);
        metadata.put("embedding_dimension", embeddingDimension);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("index_patterns", java.util.List.of(indexPattern));
        body.put("priority", 500);
        body.put("version", schemaVersion);
        body.put("_meta", metadata);
        body.put("template", Map.of(
                "settings", Map.of(
                        "number_of_shards", 1,
                        "number_of_replicas", 1,
                        "refresh_interval", "5s"),
                "mappings", mappings()));
        return body;
    }

    public Map<String, Object> mappings() {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("entryId", Map.of("type", "keyword"));
        properties.put("tenantId", Map.of("type", "keyword"));
        properties.put("sessionId", Map.of("type", "keyword"));
        properties.put("memoryType", Map.of("type", "keyword"));
        properties.put("memoryLayer", Map.of("type", "keyword"));
        properties.put("documentType", Map.of("type", "keyword"));
        properties.put("content", Map.of(
                "type", "text", "analyzer", analyzer, "search_analyzer", analyzer));
        properties.put("embedding", Map.of(
                "type", "dense_vector",
                "dims", embeddingDimension,
                "index", true,
                "similarity", "cosine",
                "index_options", Map.of(
                        "type", "hnsw", "m", 16, "ef_construction", 100)));
        properties.put("metadata", Map.of("type", "flattened", "depth_limit", 20));
        properties.put("traceId", Map.of("type", "keyword"));
        properties.put("createdAt", Map.of(
                "type", "date", "format", "strict_date_optional_time||epoch_millis"));
        properties.put("sequence", Map.of("type", "long"));
        properties.put("schemaVersion", Map.of("type", "integer"));
        properties.put("embeddingModel", Map.of("type", "keyword"));
        properties.put("embeddingDimension", Map.of("type", "integer"));
        return Map.of("dynamic", "strict", "properties", properties);
    }

    public Map<String, Object> initialIndexBody() {
        Map<String, Object> aliases = new LinkedHashMap<>();
        aliases.put(readAlias, Map.of());
        aliases.put(writeAlias, Map.of("is_write_index", true));
        return Map.of("aliases", aliases);
    }

    public String templateName() { return templateName; }
    public String physicalIndex() { return physicalIndex; }
    public String readAlias() { return readAlias; }
    public String writeAlias() { return writeAlias; }
    public int schemaVersion() { return schemaVersion; }
    public String embeddingModel() { return embeddingModel; }
    public int embeddingDimension() { return embeddingDimension; }

    private String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " 不能为空");
        }
        return value;
    }
}
