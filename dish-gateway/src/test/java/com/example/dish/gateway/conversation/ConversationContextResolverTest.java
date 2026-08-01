package com.example.dish.gateway.conversation;

import com.example.dish.common.classifier.IntentType;
import com.example.dish.common.context.AgentContext;
import com.example.dish.common.contract.RoutingDecision;
import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryTimelineEntry;
import com.example.dish.control.memory.model.MemoryTimelineRequest;
import com.example.dish.control.memory.model.MemoryTimelineResult;
import com.example.dish.control.memory.service.MemoryTimelineService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversationContextResolverTest {

    @Test
    void shouldResolveMissingOrderFromSameTenantAndSession() {
        CapturingTimelineService timeline = new CapturingTimelineService(result(entry(Map.of(
                "orderId", "ORDER-123",
                "refundReason", "送太慢了"
        ))));
        ConversationContextResolver resolver = new ConversationContextResolver(timeline);

        ConversationContextResolution resolution = resolver.resolve(routing(null, "本轮原因"), "trace-1");

        assertEquals(ContextResolutionOutcome.RESOLVED, resolution.outcome());
        assertEquals("ORDER-123", resolution.routing().context().getOrderId());
        assertEquals("本轮原因", resolution.routing().context().getRefundReason());
        assertEquals(List.of("orderId"), resolution.resolvedSlots());
        assertEquals("STORE-1", timeline.request.tenantId());
        assertEquals("SESSION-1", timeline.request.sessionId());
        assertEquals("dialogue_turn", timeline.request.memoryType());
        assertEquals(MemoryLayer.SHORT_TERM_SESSION, timeline.request.memoryLayer());
    }

    @Test
    void shouldKeepExplicitCurrentValuesOverHistory() {
        CapturingTimelineService timeline = new CapturingTimelineService(result(entry(Map.of(
                "orderId", "ORDER-OLD",
                "refundReason", "旧原因"
        ))));
        ConversationContextResolver resolver = new ConversationContextResolver(timeline);

        ConversationContextResolution resolution = resolver.resolve(routing("ORDER-NEW", "新原因"), "trace-2");

        assertEquals(ContextResolutionOutcome.EMPTY, resolution.outcome());
        assertEquals("ORDER-NEW", resolution.routing().context().getOrderId());
        assertEquals("新原因", resolution.routing().context().getRefundReason());
        assertFalse(resolution.routing().metadata().containsKey("resolvedSlots"));
    }

    @Test
    void shouldUseMostRecentNonBlankValue() {
        MemoryTimelineEntry recent = entry(Map.of("orderId", "ORDER-NEWEST"));
        MemoryTimelineEntry older = entry(Map.of("orderId", "ORDER-OLDER"));
        ConversationContextResolver resolver = new ConversationContextResolver(
                new CapturingTimelineService(new MemoryTimelineResult(List.of(recent, older), "test", 2)));

        ConversationContextResolution resolution = resolver.resolve(routing(null, "原因"), "trace-3");

        assertEquals("ORDER-NEWEST", resolution.routing().context().getOrderId());
    }

    @Test
    void shouldReportUnavailableWithoutGuessingWhenTimelineFails() {
        ConversationContextResolver resolver = new ConversationContextResolver(request -> {
            throw new IllegalStateException("memory unavailable");
        });

        ConversationContextResolution resolution = resolver.resolve(routing(null, "原因"), "trace-4");

        assertEquals(ContextResolutionOutcome.UNAVAILABLE, resolution.outcome());
        assertTrue(resolution.resolvedSlots().isEmpty());
        assertEquals(null, resolution.routing().context().getOrderId());
    }

    @Test
    void shouldNotResolveSlotsOutsideCurrentIntentDomain() {
        CapturingTimelineService timeline = new CapturingTimelineService(result(entry(Map.of(
                "dishName", "宫保鸡丁",
                "orderId", "ORDER-123"
        ))));
        ConversationContextResolver resolver = new ConversationContextResolver(timeline);

        ConversationContextResolution resolution = resolver.resolve(routing(null, "包装破损"), "trace-5");

        assertEquals(ContextResolutionOutcome.RESOLVED, resolution.outcome());
        assertEquals("ORDER-123", resolution.routing().context().getOrderId());
        assertEquals(null, resolution.routing().context().getDishName());
        assertEquals(List.of("orderId"), resolution.resolvedSlots());
    }

    private RoutingDecision routing(String orderId, String refundReason) {
        AgentContext context = AgentContext.builder()
                .sessionId("SESSION-1")
                .storeId("STORE-1")
                .intent(IntentType.CREATE_REFUND)
                .userInput("帮我退掉")
                .orderId(orderId)
                .refundReason(refundReason)
                .build();
        return RoutingDecision.builder()
                .intent(IntentType.CREATE_REFUND)
                .targetAgent(RoutingDecision.TARGET_WORK_ORDER)
                .reason("test")
                .context(context)
                .planId("plan-1")
                .executionMode("single")
                .confidence(0.9)
                .metadata(Map.of("source", "test"))
                .build();
    }

    private MemoryTimelineResult result(MemoryTimelineEntry entry) {
        return new MemoryTimelineResult(List.of(entry), "test", 1);
    }

    private MemoryTimelineEntry entry(Map<String, Object> metadata) {
        return new MemoryTimelineEntry(
                "dialogue_turn",
                MemoryLayer.SHORT_TERM_SESSION,
                "turn",
                metadata,
                "trace-old",
                Instant.now(),
                1,
                "test"
        );
    }

    private static class CapturingTimelineService implements MemoryTimelineService {
        private final MemoryTimelineResult result;
        private MemoryTimelineRequest request;

        private CapturingTimelineService(MemoryTimelineResult result) {
            this.result = result;
        }

        @Override
        public MemoryTimelineResult timeline(MemoryTimelineRequest request) {
            this.request = request;
            return result;
        }
    }
}
