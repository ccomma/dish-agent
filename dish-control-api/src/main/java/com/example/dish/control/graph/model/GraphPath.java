package com.example.dish.control.graph.model;
import java.io.Serializable; import java.util.List;
public record GraphPath(List<String> nodeIds,List<String> edgeIds,List<String> relations) implements Serializable { }
