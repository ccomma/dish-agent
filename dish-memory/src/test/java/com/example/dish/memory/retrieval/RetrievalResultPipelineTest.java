package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.memory.model.MemoryEntry;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

class RetrievalResultPipelineTest {

    @Test
    void shouldCutCandidatesAtSignificantScoreDrop() {
        RetrievalResultPipeline pipeline = new RetrievalResultPipeline(
                new CoarseReranker(),
                (query, documents) -> documents,
                new DynamicTopKSelector()
        );

        List<ScoredDocument> documents = pipeline.process(new RetrievalQuery("STORE-1", "宫保鸡丁", 4), List.of(
                document("a", 0.91, 4),
                document("b", 0.82, 3),
                document("c", 0.30, 2),
                document("d", 0.20, 1)
        ));

        Assertions.assertEquals(List.of("a", "b"), documents.stream().map(document -> document.entry().entryId()).toList());
    }

    @Test
    void shouldFallBackToCoarseOrderWhenFineRerankerFails() {
        RetrievalResultPipeline pipeline = new RetrievalResultPipeline(
                new CoarseReranker(),
                (query, documents) -> {
                    throw new IllegalStateException("reranker unavailable");
                },
                new DynamicTopKSelector()
        );

        List<ScoredDocument> documents = pipeline.process(new RetrievalQuery("STORE-1", "宫保鸡丁", 2), List.of(
                document("later", 0.80, 1),
                document("newer", 0.80, 2)
        ));

        Assertions.assertEquals("newer", documents.get(0).entry().entryId());
    }

    private ScoredDocument document(String id, double score, long sequence) {
        return new ScoredDocument(
                new MemoryEntry(id, MemoryLayer.LONG_TERM_KNOWLEDGE, "menu", id,
                        Map.of(), "trace", Instant.parse("2026-07-30T00:00:00Z"), sequence, "rrf"),
                score,
                "rrf"
        );
    }
}
