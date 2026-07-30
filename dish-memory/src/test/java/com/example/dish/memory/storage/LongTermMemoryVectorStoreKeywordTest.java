package com.example.dish.memory.storage;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryWriteRequest;
import com.example.dish.memory.model.LongTermMemoryHit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

class LongTermMemoryVectorStoreKeywordTest {

    private LongTermMemoryVectorStore vectorStore;

    @BeforeEach
    void setUp() throws Exception {
        vectorStore = new LongTermMemoryVectorStore();
        inject(vectorStore, "providerRuntime", new LongTermMemoryProviderRuntime());
        inject(vectorStore, "documentAssembler", new LongTermMemoryDocumentAssembler());
        Method init = LongTermMemoryVectorStore.class.getDeclaredMethod("init");
        init.setAccessible(true);
        init.invoke(vectorStore);
    }

    @AfterEach
    void tearDown() {
        vectorStore.clearForTest();
    }

    @Test
    void shouldRankExactDishNameAboveUnrelatedKnowledge() {
        vectorStore.index(new MemoryWriteRequest(
                "GLOBAL", "KNOWLEDGE", MemoryLayer.LONG_TERM_KNOWLEDGE,
                "menu", "宫保鸡丁包含鸡肉和花生", Map.of(), "trace-1"
        ));
        vectorStore.index(new MemoryWriteRequest(
                "GLOBAL", "KNOWLEDGE", MemoryLayer.LONG_TERM_KNOWLEDGE,
                "menu", "番茄鸡蛋汤适合清淡口味", Map.of(), "trace-2"
        ));

        List<LongTermMemoryHit> hits = vectorStore.searchByKeyword("STORE-1", "宫保鸡丁", 3);

        Assertions.assertEquals(1, hits.size());
        Assertions.assertEquals("宫保鸡丁包含鸡肉和花生", hits.get(0).content());
        Assertions.assertEquals("inmemory-bm25", hits.get(0).retrievalSource());
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
