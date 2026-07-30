package com.example.dish.memory.retrieval;

import java.util.Map;

/**
 * 召回通道的统一查询输入。
 *
 * <p>该对象只描述通道层所需的租户、检索词和候选数量，
 * 不携带上层编排或结果展示语义。</p>
 */
public record RetrievalQuery(
        String tenantId,
        String query,
        int limit,
        Map<String, String> metadataFilters
) {

    public RetrievalQuery(String tenantId, String query, int limit) {
        this(tenantId, query, limit, Map.of());
    }

    public RetrievalQuery {
        metadataFilters = metadataFilters == null ? Map.of() : Map.copyOf(metadataFilters);
    }
}
