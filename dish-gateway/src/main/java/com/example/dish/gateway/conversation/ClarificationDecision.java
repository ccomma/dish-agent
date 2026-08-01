package com.example.dish.gateway.conversation;

import java.util.List;

/**
 * 澄清决策，明确是否允许请求继续进入执行链。
 */
public record ClarificationDecision(boolean required,
                                    List<String> missingSlots,
                                    String prompt) {

    public static ClarificationDecision allow() {
        return new ClarificationDecision(false, List.of(), null);
    }
}
