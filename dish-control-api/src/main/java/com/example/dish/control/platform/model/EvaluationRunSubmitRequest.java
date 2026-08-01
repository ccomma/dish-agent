package com.example.dish.control.platform.model; import java.io.Serializable; import java.util.List;
public record EvaluationRunSubmitRequest(String tenantId,String runId,String datasetVersion,List<EvaluationObservation> observations,String operatorId,List<String> operatorRoles,String traceId) implements Serializable { }
