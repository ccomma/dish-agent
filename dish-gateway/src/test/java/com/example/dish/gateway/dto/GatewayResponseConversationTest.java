package com.example.dish.gateway.dto;

import com.example.dish.gateway.conversation.ConversationState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GatewayResponseConversationTest {

    @Test
    void shouldExposeStructuredConversationStateWithoutChangingDefaults() {
        GatewayResponse response = new GatewayResponse.GatewayResponseBuilder()
                .success(false)
                .conversationState(ConversationState.NEEDS_CLARIFICATION.name())
                .missingSlots(List.of("orderId"))
                .contextResolved(true)
                .resolvedSlots(List.of("refundReason"))
                .build();

        assertEquals("NEEDS_CLARIFICATION", response.getConversationState());
        assertEquals(List.of("orderId"), response.getMissingSlots());
        assertEquals(List.of("refundReason"), response.getResolvedSlots());
        assertFalse(new GatewayResponse().isContextResolved());
    }
}
