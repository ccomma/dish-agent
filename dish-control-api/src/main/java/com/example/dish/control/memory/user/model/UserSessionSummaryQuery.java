package com.example.dish.control.memory.user.model;

import java.io.Serializable;

public record UserSessionSummaryQuery(String tenantId, String subjectId, int limit,
                                      String traceId) implements Serializable { }
