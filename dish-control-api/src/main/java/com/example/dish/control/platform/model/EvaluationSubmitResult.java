package com.example.dish.control.platform.model; import java.io.Serializable;
public record EvaluationSubmitResult(boolean success,String status,String message,QualityReport report) implements Serializable { }
