package com.example.dish.memory.knowledge;

import com.example.dish.memory.model.MemoryEntry;

import java.util.Map;

/**
 * Provider 已融合后的长期知识命中。
 * relevanceScore 只表示最终相关性，signals 仅用于解释，不触发主引擎二次加权。
 */
public record KnowledgeSearchHit(
        MemoryEntry entry,
        double relevanceScore,
        String retrievalSource,
        Map<String, Double> signals
) {
    public KnowledgeSearchHit {
        signals = signals == null ? Map.of() : Map.copyOf(signals);
    }
}
