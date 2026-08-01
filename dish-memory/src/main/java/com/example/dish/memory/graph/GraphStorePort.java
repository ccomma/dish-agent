package com.example.dish.memory.graph;
import java.util.*; import java.time.Instant;
public interface GraphStorePort {
 record Node(String tenant,String id,String type,String name,Map<String,String> attributes,long version,String sourceTraceId,Instant updatedAt) { }
 record Edge(String tenant,String id,String from,String to,String relation,Map<String,String> attributes,long version,String sourceTraceId,Instant updatedAt) { }
 record Asset(String tenant,String id,String nodeId,String uri,String mime,String alt,String checksum,long version,String sourceTraceId,Instant updatedAt) { }
 Node node(String tenant,String id); Edge edge(String tenant,String id); Asset asset(String tenant,String id);
 void save(Node node); void save(Edge edge); void save(Asset asset); List<Edge> outgoing(String tenant,String nodeId);
 List<Node> searchNodes(String tenant,String query,int limit);
 void delete(String tenant,String entityType,String entityId);
}
