package com.example.dish.memory.knowledge.elasticsearch;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

class ElasticsearchBulkResponseTest {

    @Test
    void shouldRejectPartialFailureEvenWhenBulkHttpRequestSucceeded() {
        Map<String, Object> response = Map.of(
                "errors", true,
                "items", List.of(
                        Map.of("index", Map.of("_id", "ok-1", "status", 201)),
                        Map.of("index", Map.of(
                                "_id", "bad-2",
                                "status", 400,
                                "error", Map.of(
                                        "type", "strict_dynamic_mapping_exception",
                                        "reason", "mapping set to strict")))));

        ElasticsearchBulkWriteException error = Assertions.assertThrows(
                ElasticsearchBulkWriteException.class,
                () -> ElasticsearchBulkResponse.validate(response));

        Assertions.assertTrue(error.getMessage().contains("bad-2"));
        Assertions.assertTrue(error.getMessage().contains("400"));
        Assertions.assertTrue(error.getMessage().contains("mapping set to strict"));
        Assertions.assertEquals(List.of("bad-2"), error.failedIds());
    }

    @Test
    void shouldAcceptBulkResponseWithoutItemFailures() {
        Assertions.assertDoesNotThrow(() -> ElasticsearchBulkResponse.validate(Map.of(
                "errors", false,
                "items", List.of(Map.of("index", Map.of("_id", "ok-1", "status", 201))))));
    }

    @Test
    void shouldExposeRetryableItemFailuresForBoundedRetry() {
        Map<String, Object> response = Map.of(
                "errors", true,
                "items", List.of(Map.of("index", Map.of(
                        "_id", "busy-1", "status", 429,
                        "error", Map.of("reason", "too many requests")))));

        List<ElasticsearchBulkResponse.Failure> failures = ElasticsearchBulkResponse.failures(response);

        Assertions.assertEquals(1, failures.size());
        Assertions.assertEquals("busy-1", failures.get(0).id());
        Assertions.assertTrue(failures.get(0).retryable());
    }
}
