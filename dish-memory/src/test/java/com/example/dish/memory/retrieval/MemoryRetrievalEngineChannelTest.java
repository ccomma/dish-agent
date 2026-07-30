package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryReadRequest;
import com.example.dish.control.memory.model.MemoryReadResult;
import com.example.dish.memory.knowledge.HybridKnowledgeRetrievalPort;
import com.example.dish.memory.knowledge.KnowledgeSearchHit;
import com.example.dish.memory.model.MemoryEntry;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

class MemoryRetrievalEngineChannelTest {

    @Test
    void shouldReadLongTermKnowledgeThroughVectorChannel() throws Exception {
        MemoryEntry entry = new MemoryEntry(
                "knowledge-1",
                MemoryLayer.LONG_TERM_KNOWLEDGE,
                "menu",
                "宫保鸡丁包含鸡肉和花生",
                Map.of("documentType", "menu"),
                "trace-1",
                Instant.parse("2026-07-30T00:00:00Z"),
                7L,
                "in-memory-vector"
        );
        RetrievalChannelOrchestrator orchestrator = new RetrievalChannelOrchestrator(List.of(
                query -> List.of(new ScoredDocument(entry, 0.91, "in-memory-vector"))
        ));
        MemoryRetrievalEngine engine = new MemoryRetrievalEngine();
        inject(engine, "hybridKnowledgeRetrievalPort", port(orchestrator));
        inject(engine, "memoryRetrievalResultAssembler", new MemoryRetrievalResultAssembler());
        inject(engine, "retrievalResultCache", new RetrievalResultCache());

        MemoryReadResult result = engine.retrieve(new MemoryReadRequest(
                "STORE-1",
                "SESSION-1",
                "宫保鸡丁",
                List.of(MemoryLayer.LONG_TERM_KNOWLEDGE),
                3,
                "trace-read"
        ));

        Assertions.assertTrue(result.hit());
        Assertions.assertEquals("宫保鸡丁包含鸡肉和花生", result.snippets().get(0));
        Assertions.assertEquals("in-memory-vector", result.hits().get(0).retrievalSource());
    }

    @Test
    void shouldUseCachedResultForRepeatedCanonicalRead() throws Exception {
        AtomicInteger retrievalCalls = new AtomicInteger();
        MemoryEntry entry = new MemoryEntry(
                "knowledge-1", MemoryLayer.LONG_TERM_KNOWLEDGE, "menu", "宫保鸡丁包含鸡肉和花生",
                Map.of(), "trace-1", Instant.parse("2026-07-30T00:00:00Z"), 7L, "vector"
        );
        RetrievalChannelOrchestrator orchestrator = new RetrievalChannelOrchestrator(List.of(query -> {
            retrievalCalls.incrementAndGet();
            return List.of(new ScoredDocument(entry, 0.91, "vector"));
        }));
        MemoryRetrievalEngine engine = new MemoryRetrievalEngine();
        inject(engine, "hybridKnowledgeRetrievalPort", port(orchestrator));
        inject(engine, "memoryRetrievalResultAssembler", new MemoryRetrievalResultAssembler());
        inject(engine, "retrievalResultCache", new RetrievalResultCache(() -> 1_000L, 100L));
        MemoryReadRequest request = new MemoryReadRequest(
                "STORE-1", "SESSION-1", "宫保鸡丁", List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), 3, "trace-read"
        );

        engine.retrieve(request);
        engine.retrieve(request);

        Assertions.assertEquals(1, retrievalCalls.get());
    }

    @Test
    void shouldKeepProviderFusedRelevanceWithoutTreatingItAsVectorScoreAgain() throws Exception {
        MemoryEntry entry = new MemoryEntry(
                "knowledge-1", MemoryLayer.LONG_TERM_KNOWLEDGE, "menu", "宫保鸡丁包含鸡肉和花生",
                Map.of(), "trace-1", Instant.parse("2026-07-30T00:00:00Z"), 0L, "portable-hybrid"
        );
        RetrievalChannelOrchestrator orchestrator = new RetrievalChannelOrchestrator(List.of()) {
            @Override
            public List<ScoredDocument> retrieve(RetrievalQuery query) {
                return List.of(new ScoredDocument(entry, 0.8, "portable-hybrid"));
            }
        };
        MemoryRetrievalEngine engine = new MemoryRetrievalEngine();
        inject(engine, "hybridKnowledgeRetrievalPort", port(orchestrator));
        inject(engine, "memoryRetrievalResultAssembler", new MemoryRetrievalResultAssembler());
        inject(engine, "retrievalResultCache", new RetrievalResultCache());

        MemoryReadResult result = engine.retrieve(new MemoryReadRequest(
                "STORE-1", "SESSION-1", "无关键词重合", List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), 3, "trace-read"
        ));

        Assertions.assertEquals(0.8, result.hits().get(0).totalScore(), 0.0001);
        Assertions.assertEquals(0.8, result.hits().get(0).vectorScore(), 0.0001);
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private HybridKnowledgeRetrievalPort port(RetrievalChannelOrchestrator orchestrator) {
        return query -> orchestrator.retrieve(new RetrievalQuery(
                        query.tenantId(), query.query(), query.limit(), query.metadataFilters())).stream()
                .map(document -> new KnowledgeSearchHit(
                        document.entry(), document.score(), document.retrievalSource(), Map.of()))
                .toList();
    }
}
