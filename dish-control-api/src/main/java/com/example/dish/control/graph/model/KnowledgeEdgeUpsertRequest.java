package com.example.dish.control.graph.model;
import java.io.Serializable; import java.util.Map;
public record KnowledgeEdgeUpsertRequest(String tenantId,String edgeId,String fromNodeId,String toNodeId,String relation,Map<String,String> attributes,long expectedVersion,String traceId) implements Serializable { }
