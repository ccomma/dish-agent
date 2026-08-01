package com.example.dish.control.graph.model;
import java.io.Serializable; import java.util.Map;
public record KnowledgeNodeUpsertRequest(String tenantId,String nodeId,String nodeType,String name,Map<String,String> attributes,long expectedVersion,String traceId) implements Serializable { }
