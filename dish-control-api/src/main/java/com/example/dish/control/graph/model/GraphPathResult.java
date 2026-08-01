package com.example.dish.control.graph.model;
import java.io.Serializable; import java.util.List;
public record GraphPathResult(boolean success,String status,String message,List<GraphPath> paths) implements Serializable { }
