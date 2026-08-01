package com.example.dish.gateway.observability;

import com.example.dish.gateway.conversation.ContextResolutionOutcome;
import com.example.dish.gateway.conversation.ConversationState;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * 对话入口指标服务。
 * 只使用枚举值作为低基数标签，不记录 session、订单或菜品等业务标识。
 */
@Component
public class ConversationMetricsService {

    private final MeterRegistry meterRegistry;

    public ConversationMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordRequest(ConversationState state) {
        Counter.builder("dish.conversation.requests.total")
                .tag("state", normalize(state))
                .register(meterRegistry)
                .increment();
    }

    public void recordContext(ContextResolutionOutcome outcome) {
        Counter.builder("dish.conversation.context.total")
                .tag("outcome", normalize(outcome))
                .register(meterRegistry)
                .increment();
    }

    private String normalize(Enum<?> value) {
        return value != null ? value.name().toLowerCase(Locale.ROOT) : "unknown";
    }
}
