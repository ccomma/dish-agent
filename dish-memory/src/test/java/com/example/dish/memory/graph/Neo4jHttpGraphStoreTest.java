package com.example.dish.memory.graph;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class Neo4jHttpGraphStoreTest {
    @Test
    void shouldKeepTenantAndUserValuesInParameters() {
        RecordingTransport transport = new RecordingTransport();
        Neo4jHttpGraphStore store = new Neo4jHttpGraphStore(transport);

        store.save(new GraphStorePort.Node("STORE_A", "NODE_'_1", "DISH", "宫保鸡丁", Map.of(), 1, "TRACE", java.time.Instant.EPOCH));

        assertTrue(transport.statement.contains("tenantId:$tenant"));
        assertFalse(transport.statement.contains("NODE_'_1"));
        assertEquals("STORE_A", transport.parameters.get("tenant"));
        assertEquals("NODE_'_1", transport.parameters.get("id"));
    }

    private static class RecordingTransport implements Neo4jTransport {
        String statement; Map<String,Object> parameters;
        public List<Map<String,Object>> execute(String statement, Map<String,Object> parameters) { this.statement=statement; this.parameters=parameters; return List.of(); }
    }
}
