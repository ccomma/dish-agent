package com.example.dish.memory.retrieval;

import com.example.dish.memory.model.MemoryEntry;

/**
 * 召回通道输出的统一候选文档。
 *
 * <p>保留既有记忆条目，供后续融合、重排和结果组装继续复用当前内部模型。</p>
 */
public record ScoredDocument(
        MemoryEntry entry,
        double score,
        String retrievalSource
) {
}
