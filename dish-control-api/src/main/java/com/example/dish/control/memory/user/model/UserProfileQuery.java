package com.example.dish.control.memory.user.model;

import java.io.Serializable;

public record UserProfileQuery(String tenantId, String subjectId, String traceId) implements Serializable { }
