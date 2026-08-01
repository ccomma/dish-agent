package com.example.dish.control.platform.model; import java.io.Serializable;
public record ToolResolveResult(boolean success,boolean allowed,String status) implements Serializable { }
