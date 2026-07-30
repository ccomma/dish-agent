package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.memory.model.LongTermMemoryHit;
import com.example.dish.memory.storage.LongTermMemoryVectorStore;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

class Bm25RetrievalChannelTest {

    @Test
    void shouldAdaptKeywordHitsToSourceAwareDocuments() {
        LongTermMemoryHit hit = new LongTermMemoryHit(
                "knowledge-1",
                "menu",
                MemoryLayer.LONG_TERM_KNOWLEDGE,
                "宫保鸡丁包含鸡肉和花生",
                Map.of("documentType", "menu"),
                "trace-1",
                Instant.parse("2026-07-30T00:00:00Z"),
                7L,
                "inmemory-bm25",
                3.2
        );
        LongTermMemoryVectorStore vectorStore = new LongTermMemoryVectorStore() {
            @Override
            public List<LongTermMemoryHit> searchByKeyword(String tenantId, String query, int limit) {
                return List.of(hit);
            }
        };

        RetrievalChannel channel = new Bm25RetrievalChannel(vectorStore);

        List<ScoredDocument> documents = channel.retrieve(new RetrievalQuery("STORE-1", "宫保鸡丁", 3));

        Assertions.assertEquals(1, documents.size());
        Assertions.assertEquals("knowledge-1", documents.get(0).entry().entryId());
        Assertions.assertEquals(3.2, documents.get(0).score());
        Assertions.assertEquals("inmemory-bm25", documents.get(0).retrievalSource());
    }
}
