package com.example.dish.control.memory.user.model;

import java.io.Serializable;

public record UserMemoryDeleteRequest(String tenantId, String subjectId, String traceId) implements Serializable { }
