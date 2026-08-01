package com.example.dish.control.platform.model; import java.io.Serializable; import java.util.List;
public record ToolRegistrationUpsertRequest(String tenantId,String toolName,String owner,String riskLevel,String status,List<String> allowedAgents,long expectedVersion,String operatorId,List<String> operatorRoles,String traceId) implements Serializable { }
