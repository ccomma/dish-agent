package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryReadRequest;
import com.example.dish.control.memory.model.MemoryReadResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

/**
 * 检索结果短时缓存。
 * 以租户、会话、记忆层、查询和 TopK 共同构成 key，并用 TTL 保证知识更新后不会长期陈旧。
 */
@Component
public class RetrievalResultCache {

    private final ConcurrentMap<String, CacheEntry> entries = new ConcurrentHashMap<>();
    private final LongSupplier nowSupplier;

    @Value("${memory.retrieval.result-cache.ttl-ms:30000}")
    private long ttlMillis = 30_000L;

    public RetrievalResultCache() {
        this(System::currentTimeMillis, 30_000L);
    }

    RetrievalResultCache(LongSupplier nowSupplier, long ttlMillis) {
        this.nowSupplier = nowSupplier;
        this.ttlMillis = ttlMillis;
    }

    public java.util.Optional<MemoryReadResult> get(MemoryReadRequest request) {
        if (request == null || ttlMillis <= 0) {
            return java.util.Optional.empty();
        }
        String key = cacheKey(request);
        CacheEntry entry = entries.get(key);
        if (entry == null) {
            return java.util.Optional.empty();
        }
        if (entry.expiresAtMillis() <= nowSupplier.getAsLong()) {
            entries.remove(key, entry);
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(entry.result());
    }

    public void put(MemoryReadRequest request, MemoryReadResult result) {
        if (request == null || result == null || ttlMillis <= 0) {
            return;
        }
        entries.put(cacheKey(request), new CacheEntry(result, nowSupplier.getAsLong() + ttlMillis));
    }

    public void invalidateAll() {
        entries.clear();
    }

    private String cacheKey(MemoryReadRequest request) {
        String layers = request.memoryLayers() == null ? "DEFAULT" : request.memoryLayers().stream()
                .map(MemoryLayer::name)
                .sorted(Comparator.naturalOrder())
                .reduce((left, right) -> left + "," + right)
                .orElse("DEFAULT");
        return String.join("|",
                safe(request.tenantId()), safe(request.sessionId()), layers,
                safe(request.query()), String.valueOf(request.limit()));
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private record CacheEntry(MemoryReadResult result, long expiresAtMillis) {
    }
}
