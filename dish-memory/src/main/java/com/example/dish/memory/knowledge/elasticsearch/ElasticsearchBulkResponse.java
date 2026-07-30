package com.example.dish.memory.knowledge.elasticsearch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Elasticsearch bulk 响应的部分失败校验器。 */
public final class ElasticsearchBulkResponse {

    private ElasticsearchBulkResponse() {
    }

    public static void validate(Map<String, Object> response) {
        List<Failure> failures = failures(response);
        if (failures.isEmpty()) {
            return;
        }
        List<String> failedIds = failures.stream().map(Failure::id).toList();
        List<String> details = failures.stream()
                .map(failure -> "_id=" + failure.id() + ", status=" + failure.status()
                        + ", reason=" + failure.reason())
                .toList();
        throw new ElasticsearchBulkWriteException(
                "Elasticsearch bulk 部分失败: " + String.join("; ", details), failedIds);
    }

    public static List<Failure> failures(Map<String, Object> response) {
        if (response == null || !Boolean.TRUE.equals(response.get("errors"))) {
            return List.of();
        }
        List<Failure> failures = new ArrayList<>();
        Object itemsNode = response.get("items");
        if (itemsNode instanceof List<?> items) {
            for (Object itemNode : items) {
                Map<String, Object> item = map(itemNode);
                Map<String, Object> result = item.isEmpty()
                        ? Map.of() : map(item.values().iterator().next());
                int status = result.get("status") instanceof Number number ? number.intValue() : 0;
                if (status < 300 && !result.containsKey("error")) {
                    continue;
                }
                String id = String.valueOf(result.getOrDefault("_id", "<unknown>"));
                String reason = String.valueOf(map(result.get("error")).getOrDefault("reason", "unknown"));
                failures.add(new Failure(id, status, reason));
            }
        }
        if (failures.isEmpty()) {
            failures.add(new Failure("<unknown>", 0, "bulk response errors=true，但未返回可解析的失败 item"));
        }
        return List.copyOf(failures);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return value instanceof Map<?, ?> ? (Map<String, Object>) value : Map.of();
    }

    /** 单个 bulk item 的标准化失败信息。 */
    public record Failure(String id, int status, String reason) {
        public boolean retryable() {
            return status == 429 || status == 502 || status == 503;
        }
    }
}
