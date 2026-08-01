package com.example.dish.gateway.conversation;

/**
 * 对话入口状态，用于区分上下文解析、澄清与业务执行结果。
 */
public enum ConversationState {
    COMPLETED,
    CONTEXT_RESOLVED,
    NEEDS_CLARIFICATION,
    FAILED,
    WAITING_APPROVAL,
    BLOCKED
}
