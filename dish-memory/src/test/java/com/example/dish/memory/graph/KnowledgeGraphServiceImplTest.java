package com.example.dish.memory.graph;

import com.example.dish.control.graph.model.*;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class KnowledgeGraphServiceImplTest {
    @Test
    void shouldTraverseBoundedTenantScopedPathsWithoutCycling() {
        InMemoryGraphStore store = new InMemoryGraphStore();
        KnowledgeGraphServiceImpl service = new KnowledgeGraphServiceImpl(store);
        service.upsertNode(node("A", "宫保鸡丁"));
        service.upsertNode(node("B", "花生"));
        service.upsertNode(node("C", "坚果"));
        service.upsertEdge(edge("E1", "A", "B", "CONTAINS"));
        service.upsertEdge(edge("E2", "B", "C", "IS_A"));
        service.upsertEdge(edge("E3", "C", "A", "RELATED"));

        GraphPathResult result = service.findPaths(new GraphPathQuery("STORE_A", "A", null, 3, 10, "TRACE_Q"));

        assertTrue(result.success());
        assertEquals(2, result.paths().size());
        assertTrue(service.findPaths(new GraphPathQuery("STORE_B", "A", null, 3, 10, "TRACE_B")).paths().isEmpty());
        assertFalse(service.findPaths(new GraphPathQuery("STORE_A", "A", null, 4, 10, "TRACE_BAD")).success());
    }

    @Test
    void shouldRejectMissingEndpointAndUnsafeAsset() {
        KnowledgeGraphServiceImpl service = new KnowledgeGraphServiceImpl(new InMemoryGraphStore());
        service.upsertNode(node("A", "宫保鸡丁"));

        assertFalse(service.upsertEdge(edge("E1", "A", "MISSING", "CONTAINS")).success());
        assertFalse(service.upsertAsset(new KnowledgeAssetUpsertRequest("STORE_A", "IMG1", "A",
                "file:///tmp/a.png", "image/png", "菜品图", "sha256:abc", 0, "TRACE_A")).success());
        assertTrue(service.upsertAsset(new KnowledgeAssetUpsertRequest("STORE_A", "IMG1", "A",
                "https://cdn.example.com/a.png", "image/png", "菜品图", "sha256:abc", 0, "TRACE_A")).success());
        assertTrue(service.delete(new GraphDeleteRequest("STORE_A", "NODE", "A", "TRACE_D")).success());
        assertTrue(service.delete(new GraphDeleteRequest("STORE_A", "NODE", "A", "TRACE_D2")).success());
        assertTrue(service.findPaths(new GraphPathQuery("STORE_A", "A", null, 1, 10, "TRACE_Q")).paths().isEmpty());
    }

    @Test
    void shouldRejectDeleteWithoutTraceId() {
        InMemoryGraphStore store = new InMemoryGraphStore();
        KnowledgeGraphServiceImpl service = new KnowledgeGraphServiceImpl(store);
        service.upsertNode(node("A", "宫保鸡丁"));

        GraphWriteResult result = service.delete(new GraphDeleteRequest("STORE_A", "NODE", "A", ""));

        assertFalse(result.success());
        assertNotNull(store.node("STORE_A", "A"));
    }

    private KnowledgeNodeUpsertRequest node(String id, String name) { return new KnowledgeNodeUpsertRequest("STORE_A", id, "DISH", name, Map.of(), 0, "TRACE"); }
    private KnowledgeEdgeUpsertRequest edge(String id, String from, String to, String relation) { return new KnowledgeEdgeUpsertRequest("STORE_A", id, from, to, relation, Map.of(), 0, "TRACE"); }
}
