package com.example.dish.memory.observability;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/** 用户记忆低基数指标，只使用固定 operation/outcome 标签。 */
@Component
public class UserMemoryMetrics {
    private final MeterRegistry registry;
    public UserMemoryMetrics(MeterRegistry registry) { this.registry = registry; }
    public void record(String operation, String outcome) {
        registry.counter("dish.memory.user_memory.operations.total", "operation", operation, "outcome", outcome).increment();
    }
}
