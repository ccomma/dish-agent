package com.example.dish.control.graph.model;
import java.io.Serializable;
public record KnowledgeAssetUpsertRequest(String tenantId,String assetId,String nodeId,String uri,String mimeType,String altText,String checksum,long expectedVersion,String traceId) implements Serializable { }
