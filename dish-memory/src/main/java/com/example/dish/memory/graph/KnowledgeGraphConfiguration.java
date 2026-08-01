package com.example.dish.memory.graph;
import org.springframework.beans.factory.annotation.Value; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration; import java.time.Duration;
@Configuration
public class KnowledgeGraphConfiguration {
 @Bean public GraphStorePort graphStorePort(@Value("${memory.knowledge-graph.provider:inmemory}")String provider,@Value("${memory.knowledge-graph.neo4j.base-url:http://localhost:7474}")String url,@Value("${memory.knowledge-graph.neo4j.database:neo4j}")String db,@Value("${memory.knowledge-graph.neo4j.username:neo4j}")String user,@Value("${memory.knowledge-graph.neo4j.password:}")String pass){if("neo4j".equalsIgnoreCase(provider))return new Neo4jHttpGraphStore(new RestNeo4jTransport(url,db,user,pass,Duration.ofSeconds(2)));return new InMemoryGraphStore();}
}
