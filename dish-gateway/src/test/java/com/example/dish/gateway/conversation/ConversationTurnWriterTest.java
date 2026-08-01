package com.example.dish.gateway.conversation;

import com.example.dish.common.classifier.IntentType;
import com.example.dish.common.context.AgentContext;
import com.example.dish.common.contract.RoutingDecision;
import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryWriteRequest;
import com.example.dish.control.memory.service.MemoryWriteService;
import com.example.dish.gateway.dto.GatewayResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversationTurnWriterTest {

    @Test
    void shouldWriteDialogueTurnWithResolvedContextMetadata() {
        CapturingWriteService memory = new CapturingWriteService(true);
        ConversationTurnWriter writer = new ConversationTurnWriter(memory, 80);
        RoutingDecision routing = routing();
        GatewayResponse response = new GatewayResponse.GatewayResponseBuilder()
                .success(true)
                .content("退款申请已提交")
                .conversationState(ConversationState.CONTEXT_RESOLVED.name())
                .contextResolved(true)
                .resolvedSlots(List.of("orderId"))
                .build();

        writer.write(routing, response, "trace-1");

        MemoryWriteRequest request = memory.request;
        assertEquals("STORE-1", request.tenantId());
        assertEquals("SESSION-1", request.sessionId());
        assertEquals(MemoryLayer.SHORT_TERM_SESSION, request.memoryLayer());
        assertEquals("dialogue_turn", request.memoryType());
        assertTrue(request.content().contains("帮我退掉"));
        assertEquals("ORDER-1", request.metadata().get("orderId"));
        assertEquals("CONTEXT_RESOLVED", request.metadata().get("conversationState"));
        assertEquals(List.of("orderId"), request.metadata().get("resolvedSlots"));
    }

    @Test
    void shouldBoundContentAndNeverOverrideBusinessResponseOnWriteFailure() {
        ConversationTurnWriter falseWriter = new ConversationTurnWriter(new CapturingWriteService(false), 24);
        ConversationTurnWriter throwingWriter = new ConversationTurnWriter(request -> {
            throw new IllegalStateException("down");
        }, 24);

        assertDoesNotThrow(() -> falseWriter.write(routing(), response("很长的响应内容用于验证截断"), "trace-2"));
        assertDoesNotThrow(() -> throwingWriter.write(routing(), response("响应"), "trace-3"));
    }

    private RoutingDecision routing() {
        return RoutingDecision.builder()
                .intent(IntentType.CREATE_REFUND)
                .targetAgent(RoutingDecision.TARGET_WORK_ORDER)
                .context(AgentContext.builder()
                        .storeId("STORE-1")
                        .sessionId("SESSION-1")
                        .intent(IntentType.CREATE_REFUND)
                        .userInput("帮我退掉")
                        .orderId("ORDER-1")
                        .refundReason("送太慢")
                        .build())
                .planId("plan-1")
                .metadata(Map.of())
                .build();
    }

    private GatewayResponse response(String content) {
        return new GatewayResponse.GatewayResponseBuilder()
                .success(true)
                .content(content)
                .conversationState(ConversationState.COMPLETED.name())
                .build();
    }

    private static class CapturingWriteService implements MemoryWriteService {
        private final boolean result;
        private MemoryWriteRequest request;

        private CapturingWriteService(boolean result) {
            this.result = result;
        }

        @Override
        public boolean write(MemoryWriteRequest request) {
            this.request = request;
            return result;
        }
    }
}
