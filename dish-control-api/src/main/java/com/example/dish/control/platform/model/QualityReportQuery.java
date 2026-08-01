package com.example.dish.control.platform.model; import java.io.Serializable;
public record QualityReportQuery(String tenantId,String runId,String traceId) implements Serializable { }
