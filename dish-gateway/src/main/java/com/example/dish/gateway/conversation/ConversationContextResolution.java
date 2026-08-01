package com.example.dish.gateway.conversation;

import com.example.dish.common.contract.RoutingDecision;

import java.util.List;

/**
 * 会话上下文解析结果，携带更新后的路由和可观测结果。
 */
public record ConversationContextResolution(RoutingDecision routing,
                                            ContextResolutionOutcome outcome,
                                            List<String> resolvedSlots) {
}
