package com.example.dish.control.graph.model;
import java.io.Serializable;
public record GraphPathQuery(String tenantId,String startNodeId,String relation,int maxHops,int limit,String traceId) implements Serializable { }
