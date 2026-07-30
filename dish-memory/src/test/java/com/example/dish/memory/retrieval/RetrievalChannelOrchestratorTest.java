package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.memory.model.MemoryEntry;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

class RetrievalChannelOrchestratorTest {

    @Test
    void shouldKeepAvailableChannelResultsWhenAnotherChannelFails() {
        RetrievalChannel successfulChannel = query -> List.of(new ScoredDocument(
                new MemoryEntry(
                        "knowledge-1",
                        MemoryLayer.LONG_TERM_KNOWLEDGE,
                        "menu",
                        "宫保鸡丁包含鸡肉和花生",
                        Map.of(),
                        "trace-1",
                        Instant.parse("2026-07-30T00:00:00Z"),
                        7L,
                        "in-memory-vector"
                ),
                0.91,
                "in-memory-vector"
        ));
        RetrievalChannel failedChannel = query -> {
            throw new IllegalStateException("bm25 unavailable");
        };

        RetrievalChannelOrchestrator orchestrator = new RetrievalChannelOrchestrator(List.of(successfulChannel, failedChannel));

        List<ScoredDocument> documents = orchestrator.retrieve(new RetrievalQuery("STORE-1", "宫保鸡丁", 3));

        Assertions.assertEquals(1, documents.size());
        Assertions.assertEquals("knowledge-1", documents.get(0).entry().entryId());
    }

    @Test
    void shouldReturnFastChannelResultsWhenSlowChannelTimesOut() {
        MemoryEntry fastEntry = new MemoryEntry(
                "knowledge-fast", MemoryLayer.LONG_TERM_KNOWLEDGE, "menu", "宫保鸡丁",
                Map.of(), "trace-1", Instant.parse("2026-07-30T00:00:00Z"), 7L, "vector"
        );
        RetrievalChannel fastChannel = query -> List.of(new ScoredDocument(fastEntry, 0.91, "vector"));
        RetrievalChannel slowChannel = query -> {
            try {
                Thread.sleep(1200);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return List.of();
        };
        RetrievalChannelOrchestrator orchestrator = new RetrievalChannelOrchestrator(List.of(fastChannel, slowChannel));

        long startedAt = System.nanoTime();
        List<ScoredDocument> documents = orchestrator.retrieve(new RetrievalQuery("STORE-1", "宫保鸡丁", 3));
        long elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000;

        Assertions.assertEquals(1, documents.size());
        Assertions.assertEquals("knowledge-fast", documents.get(0).entry().entryId());
        Assertions.assertTrue(elapsedMillis < 900,
                () -> "慢通道不应阻塞超过超时边界，实际耗时 " + elapsedMillis + "ms");
    }

    @Test
    void shouldFuseDuplicateDocumentsReturnedBySeparateChannels() {
        MemoryEntry entry = new MemoryEntry(
                "knowledge-1", MemoryLayer.LONG_TERM_KNOWLEDGE, "menu", "宫保鸡丁",
                Map.of(), "trace-1", Instant.parse("2026-07-30T00:00:00Z"), 7L, "vector"
        );
        RetrievalChannel vectorChannel = query -> List.of(new ScoredDocument(entry, 0.91, "vector"));
        RetrievalChannel bm25Channel = query -> List.of(new ScoredDocument(entry, 3.2, "bm25"));
        RetrievalChannelOrchestrator orchestrator = new RetrievalChannelOrchestrator(List.of(vectorChannel, bm25Channel));

        List<ScoredDocument> documents = orchestrator.retrieve(new RetrievalQuery("STORE-1", "宫保鸡丁", 3));

        Assertions.assertEquals(1, documents.size());
        Assertions.assertTrue(documents.get(0).retrievalSource().contains("vector"));
        Assertions.assertTrue(documents.get(0).retrievalSource().contains("bm25"));
    }

    @Test
    void shouldFilterCandidatesByDomainMetadataBeforeFusion() {
        MemoryEntry menu = new MemoryEntry(
                "menu-1", MemoryLayer.LONG_TERM_KNOWLEDGE, "menu", "宫保鸡丁",
                Map.of("documentType", "menu", "cuisine", "川菜"), "trace-1",
                Instant.parse("2026-07-30T00:00:00Z"), 7L, "vector"
        );
        MemoryEntry policy = new MemoryEntry(
                "policy-1", MemoryLayer.LONG_TERM_KNOWLEDGE, "policy", "退款规则",
                Map.of("documentType", "policy"), "trace-2",
                Instant.parse("2026-07-30T00:00:00Z"), 6L, "vector"
        );
        RetrievalChannel channel = query -> List.of(
                new ScoredDocument(menu, 0.91, "vector"),
                new ScoredDocument(policy, 0.80, "vector")
        );
        RetrievalChannelOrchestrator orchestrator = new RetrievalChannelOrchestrator(List.of(channel));

        List<ScoredDocument> documents = orchestrator.retrieve(
                new RetrievalQuery("STORE-1", "规则", 3, Map.of("documentType", "policy"))
        );

        Assertions.assertEquals(1, documents.size());
        Assertions.assertEquals("policy-1", documents.get(0).entry().entryId());
    }
}
