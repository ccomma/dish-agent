package com.example.dish.control.memory.user.model;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record UserProfile(String tenantId, String subjectId, Map<String, List<String>> preferences,
                          long version, String sourceSessionId, String sourceTraceId,
                          Instant updatedAt, Instant expiresAt) implements Serializable { }
