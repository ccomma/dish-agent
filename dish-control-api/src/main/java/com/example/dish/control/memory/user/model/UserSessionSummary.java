package com.example.dish.control.memory.user.model;

import java.io.Serializable;
import java.time.Instant;

public record UserSessionSummary(String tenantId, String subjectId, String sessionId,
                                 String lastIntent, String conversationState, int turnCount,
                                 long version, String sourceTraceId, Instant updatedAt,
                                 Instant expiresAt) implements Serializable { }
