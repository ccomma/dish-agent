package com.example.dish.control.graph.model;
import java.io.Serializable;
public record GraphDeleteRequest(String tenantId,String entityType,String entityId,String traceId) implements Serializable { }
