package com.example.dish.control.memory.user.model;

import java.io.Serializable;
import java.util.List;

public record UserSessionSummaryResult(boolean success, String status, String message,
                                       UserSessionSummary summary,
                                       List<UserSessionSummary> summaries) implements Serializable { }
