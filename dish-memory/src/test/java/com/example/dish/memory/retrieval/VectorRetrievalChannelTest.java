package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.memory.model.LongTermMemoryHit;
import com.example.dish.memory.storage.LongTermMemoryVectorStore;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

class VectorRetrievalChannelTest {

    @Test
    void shouldAdaptLongTermVectorHitsToSourceAwareDocuments() {
        LongTermMemoryHit hit = new LongTermMemoryHit(
                "knowledge-1",
                "menu",
                MemoryLayer.LONG_TERM_KNOWLEDGE,
                "宫保鸡丁包含鸡肉和花生",
                Map.of("documentType", "menu"),
                "trace-1",
                Instant.parse("2026-07-30T00:00:00Z"),
                7L,
                "in-memory-vector",
                0.91
        );
        LongTermMemoryVectorStore vectorStore = new LongTermMemoryVectorStore() {
            @Override
            public List<LongTermMemoryHit> search(String tenantId, String query, int limit) {
                return List.of(hit);
            }
        };

        RetrievalChannel channel = new VectorRetrievalChannel(vectorStore);

        List<ScoredDocument> documents = channel.retrieve(new RetrievalQuery("STORE-1", "宫保鸡丁", 3));

        Assertions.assertEquals(1, documents.size());
        Assertions.assertEquals("knowledge-1", documents.get(0).entry().entryId());
        Assertions.assertEquals("宫保鸡丁包含鸡肉和花生", documents.get(0).entry().content());
        Assertions.assertEquals(0.91, documents.get(0).score());
        Assertions.assertEquals("in-memory-vector", documents.get(0).retrievalSource());
    }
}
