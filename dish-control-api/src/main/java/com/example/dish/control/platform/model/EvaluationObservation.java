package com.example.dish.control.platform.model; import java.io.Serializable;
public record EvaluationObservation(String caseId,String expectedIntent,String actualIntent,boolean success,long latencyMs,String traceId) implements Serializable { }
