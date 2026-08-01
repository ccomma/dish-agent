package com.example.dish.gateway.conversation;

/**
 * 会话上下文查询结果，用作稳定的低基数观测标签。
 */
public enum ContextResolutionOutcome {
    RESOLVED,
    EMPTY,
    UNAVAILABLE
}
