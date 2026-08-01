package com.example.dish.memory.graph;
import java.util.List; import java.util.Map;
public interface Neo4jTransport { List<Map<String,Object>> execute(String statement, Map<String,Object> parameters); }
