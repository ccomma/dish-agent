package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.memory.model.MemoryEntry;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

class RrfFusionTest {

    @Test
    void shouldPromoteDocumentReturnedByBothChannels() {
        ScoredDocument documentA = document("a", "vector", 0.9);
        ScoredDocument documentBFromVector = document("b", "vector", 0.8);
        ScoredDocument documentBFromBm25 = document("b", "bm25", 4.2);
        ScoredDocument documentC = document("c", "bm25", 3.7);

        List<ScoredDocument> fused = new RrfFusion().fuse(List.of(
                List.of(documentA, documentBFromVector),
                List.of(documentBFromBm25, documentC)
        ));

        Assertions.assertEquals(3, fused.size());
        Assertions.assertEquals("b", fused.get(0).entry().entryId());
        Assertions.assertTrue(fused.get(0).retrievalSource().contains("vector"));
        Assertions.assertTrue(fused.get(0).retrievalSource().contains("bm25"));
    }

    private ScoredDocument document(String id, String source, double score) {
        return new ScoredDocument(
                new MemoryEntry(id, MemoryLayer.LONG_TERM_KNOWLEDGE, "menu", id,
                        Map.of(), "trace", Instant.parse("2026-07-30T00:00:00Z"), 1L, source),
                score,
                source
        );
    }
}
