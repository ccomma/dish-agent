package com.example.dish.memory.knowledge.elasticsearch;

import java.util.Map;

/** 一条使用稳定文档 ID 的 Elasticsearch 幂等 bulk upsert 操作。 */
public record ElasticsearchBulkOperation(String id, Map<String, Object> source) {

    public ElasticsearchBulkOperation {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("bulk document id 不能为空");
        }
        source = source == null ? Map.of() : Map.copyOf(source);
    }
}
