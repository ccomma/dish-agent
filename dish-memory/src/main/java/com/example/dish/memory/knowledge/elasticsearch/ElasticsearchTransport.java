package com.example.dish.memory.knowledge.elasticsearch;

import java.util.Map;
import java.util.List;

/**
 * Elasticsearch HTTP 交互边界，便于用契约测试验证请求而不依赖真实集群。
 */
public interface ElasticsearchTransport {

    default boolean indexTemplateExists(String templateName) {
        return false;
    }

    default Map<String, Object> indexTemplate(String templateName) {
        return Map.of();
    }

    default void putIndexTemplate(String templateName, Map<String, Object> template) {
        throw new UnsupportedOperationException("当前 transport 不支持 template 管理");
    }

    default boolean indexExists(String index) {
        return false;
    }

    default void createIndex(String index, Map<String, Object> body) {
        throw new UnsupportedOperationException("当前 transport 不支持索引创建");
    }

    default Map<String, Object> mapping(String indexOrAlias) {
        return Map.of();
    }

    default Map<String, Object> alias(String alias) {
        return Map.of();
    }

    default void bulk(String writeAlias, List<ElasticsearchBulkOperation> operations) {
        throw new UnsupportedOperationException("当前 transport 不支持 bulk 写入");
    }

    Map<String, Object> search(String index, Map<String, Object> body);
}
