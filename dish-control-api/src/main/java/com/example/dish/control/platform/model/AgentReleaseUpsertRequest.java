package com.example.dish.control.platform.model; import java.io.Serializable; import java.util.List;
public record AgentReleaseUpsertRequest(String tenantId,String agentName,String version,String status,int rolloutPercent,long expectedVersion,String operatorId,List<String> operatorRoles,String traceId) implements Serializable { }
