package com.example.dish.gateway.conversation;

import com.example.dish.common.classifier.IntentType;
import com.example.dish.common.context.AgentContext;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversationClarificationPolicyTest {

    private final ConversationClarificationPolicy policy = new ConversationClarificationPolicy();

    @Test
    void shouldRequireDishNameForInventoryQuery() {
        ClarificationDecision decision = policy.evaluate(context(IntentType.QUERY_INVENTORY, null, null, null));

        assertTrue(decision.required());
        assertEquals(List.of("dishName"), decision.missingSlots());
        assertTrue(decision.prompt().contains("菜品"));
    }

    @Test
    void shouldRequireOrderAndReasonForRefund() {
        ClarificationDecision decision = policy.evaluate(context(IntentType.CREATE_REFUND, null, null, null));

        assertTrue(decision.required());
        assertEquals(List.of("orderId", "refundReason"), decision.missingSlots());
    }

    @Test
    void shouldAllowCompleteOrderQueryAndOpenDishQuestion() {
        assertFalse(policy.evaluate(context(IntentType.QUERY_ORDER, null, "ORDER-1", null)).required());
        assertFalse(policy.evaluate(context(IntentType.DISH_QUESTION, null, null, null)).required());
    }

    private AgentContext context(IntentType intent, String dishName, String orderId, String refundReason) {
        return AgentContext.builder()
                .sessionId("SESSION-1")
                .storeId("STORE-1")
                .intent(intent)
                .dishName(dishName)
                .orderId(orderId)
                .refundReason(refundReason)
                .build();
    }
}
