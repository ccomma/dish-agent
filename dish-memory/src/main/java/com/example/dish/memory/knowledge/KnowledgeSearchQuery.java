package com.example.dish.memory.knowledge;

import java.util.Map;

/**
 * 与具体检索产品无关的长期知识查询。
 */
public record KnowledgeSearchQuery(
        String tenantId,
        String query,
        int limit,
        Map<String, String> metadataFilters
) {
    public KnowledgeSearchQuery {
        metadataFilters = metadataFilters == null ? Map.of() : Map.copyOf(metadataFilters);
    }
}
