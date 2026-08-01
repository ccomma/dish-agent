package com.example.dish.control.platform.model; import java.io.Serializable;
public record QualityReport(String tenantId,String runId,String datasetVersion,int sampleSize,double successRate,double intentAccuracy,long p95LatencyMs) implements Serializable { }
