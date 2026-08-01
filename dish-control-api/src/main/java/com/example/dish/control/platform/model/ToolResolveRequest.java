package com.example.dish.control.platform.model; import java.io.Serializable;
public record ToolResolveRequest(String tenantId,String toolName,String agentName,String traceId) implements Serializable { }
