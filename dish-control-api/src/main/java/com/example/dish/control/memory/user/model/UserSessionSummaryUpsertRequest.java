package com.example.dish.control.memory.user.model;

import java.io.Serializable;

public record UserSessionSummaryUpsertRequest(String tenantId, String subjectId, String sessionId,
                                              String lastIntent, String conversationState, int turnCount,
                                              long expectedVersion, String traceId) implements Serializable { }
