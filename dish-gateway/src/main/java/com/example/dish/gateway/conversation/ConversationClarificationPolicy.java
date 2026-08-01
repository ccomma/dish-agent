package com.example.dish.gateway.conversation;

import com.example.dish.common.classifier.IntentType;
import com.example.dish.common.context.AgentContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 对话澄清策略。
 * 只约束会触发业务工具的关键槽位，避免把开放式知识问答误判为不完整请求。
 */
@Component
public class ConversationClarificationPolicy {

    public ClarificationDecision evaluate(AgentContext context) {
        if (context == null || context.getIntent() == null) {
            return ClarificationDecision.allow();
        }

        List<String> missingSlots = new ArrayList<>();
        IntentType intent = context.getIntent();
        if (intent == IntentType.QUERY_INVENTORY && isBlank(context.getDishName())) {
            missingSlots.add("dishName");
        }
        if ((intent == IntentType.QUERY_ORDER || intent == IntentType.CREATE_REFUND)
                && isBlank(context.getOrderId())) {
            missingSlots.add("orderId");
        }
        if (intent == IntentType.CREATE_REFUND && isBlank(context.getRefundReason())) {
            missingSlots.add("refundReason");
        }
        if (missingSlots.isEmpty()) {
            return ClarificationDecision.allow();
        }
        return new ClarificationDecision(true, List.copyOf(missingSlots), promptFor(missingSlots));
    }

    private String promptFor(List<String> missingSlots) {
        if (missingSlots.size() == 1 && missingSlots.contains("dishName")) {
            return "请告诉我需要查询库存的菜品名称。";
        }
        if (missingSlots.size() == 1 && missingSlots.contains("orderId")) {
            return "请告诉我需要处理的订单号。";
        }
        if (missingSlots.size() == 1 && missingSlots.contains("refundReason")) {
            return "请补充本次退款的原因。";
        }
        return "请补充需要处理的订单号和退款原因。";
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
