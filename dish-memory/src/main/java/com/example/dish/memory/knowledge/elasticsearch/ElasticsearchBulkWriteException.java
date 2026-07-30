package com.example.dish.memory.knowledge.elasticsearch;

import java.util.List;

/** Elasticsearch bulk 请求存在单项失败时抛出的异常。 */
public class ElasticsearchBulkWriteException extends RuntimeException {

    private final List<String> failedIds;

    public ElasticsearchBulkWriteException(String message, List<String> failedIds) {
        super(message);
        this.failedIds = List.copyOf(failedIds);
    }

    public List<String> failedIds() {
        return failedIds;
    }
}
