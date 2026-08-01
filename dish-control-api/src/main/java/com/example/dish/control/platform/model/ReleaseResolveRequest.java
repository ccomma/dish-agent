package com.example.dish.control.platform.model; import java.io.Serializable;
public record ReleaseResolveRequest(String tenantId,String agentName,String subjectId,String sessionId,String traceId) implements Serializable { }
