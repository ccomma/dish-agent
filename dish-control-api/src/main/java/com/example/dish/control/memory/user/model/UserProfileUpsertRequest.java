package com.example.dish.control.memory.user.model;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

public record UserProfileUpsertRequest(String tenantId, String subjectId, String sessionId,
                                       Map<String, List<String>> preferences, long expectedVersion,
                                       String traceId) implements Serializable { }
