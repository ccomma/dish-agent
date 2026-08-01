package com.example.dish.gateway.observability;

import com.example.dish.gateway.conversation.ContextResolutionOutcome;
import com.example.dish.gateway.conversation.ConversationState;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConversationMetricsServiceTest {

    @Test
    void shouldRecordOnlyStableConversationTags() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ConversationMetricsService metrics = new ConversationMetricsService(registry);

        metrics.recordRequest(ConversationState.NEEDS_CLARIFICATION);
        metrics.recordContext(ContextResolutionOutcome.UNAVAILABLE);

        assertEquals(1.0, registry.get("dish.conversation.requests.total")
                .tag("state", "needs_clarification").counter().count());
        assertEquals(1.0, registry.get("dish.conversation.context.total")
                .tag("outcome", "unavailable").counter().count());
    }
}
