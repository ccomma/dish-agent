package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryReadRequest;
import com.example.dish.control.memory.model.MemoryReadResult;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

class RetrievalResultCacheTest {

    @Test
    void shouldReuseExactQueryResultWithinTtlAndExpireItAfterward() {
        AtomicLong now = new AtomicLong(1_000L);
        RetrievalResultCache cache = new RetrievalResultCache(now::get, 100L);
        MemoryReadRequest request = new MemoryReadRequest(
                "STORE-1", "SESSION-1", "宫保鸡丁", List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), 3, "trace-1"
        );
        MemoryReadResult result = new MemoryReadResult(List.of("宫保鸡丁"), "vector+bm25", true, List.of());

        cache.put(request, result);
        Assertions.assertEquals(result, cache.get(request).orElseThrow());

        now.set(1_101L);
        Assertions.assertTrue(cache.get(request).isEmpty());
    }

    @Test
    void shouldNotShareResultAcrossTenants() {
        RetrievalResultCache cache = new RetrievalResultCache(() -> 1_000L, 100L);
        MemoryReadRequest storeOne = new MemoryReadRequest(
                "STORE-1", "SESSION-1", "宫保鸡丁", List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), 3, "trace-1"
        );
        MemoryReadRequest storeTwo = new MemoryReadRequest(
                "STORE-2", "SESSION-1", "宫保鸡丁", List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), 3, "trace-2"
        );

        cache.put(storeOne, new MemoryReadResult(List.of("STORE-1 内容"), "vector", true, List.of()));

        Assertions.assertTrue(cache.get(storeTwo).isEmpty());
    }

    @Test
    void shouldClearAllResultsAfterKnowledgeWrite() {
        RetrievalResultCache cache = new RetrievalResultCache(() -> 1_000L, 100L);
        MemoryReadRequest request = new MemoryReadRequest(
                "STORE-1", "SESSION-1", "宫保鸡丁", List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), 3, "trace-1"
        );
        cache.put(request, new MemoryReadResult(List.of("旧知识"), "vector", true, List.of()));

        cache.invalidateAll();

        Assertions.assertTrue(cache.get(request).isEmpty());
    }
}
