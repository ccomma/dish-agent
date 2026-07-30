package com.example.dish.memory.retrieval;

import com.example.dish.memory.model.LongTermMemoryHit;
import com.example.dish.memory.model.MemoryEntry;
import com.example.dish.memory.storage.LongTermMemoryVectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 长期知识向量召回通道。
 *
 * <p>该适配层复用既有向量存储能力，把命中结果转换为通道统一候选，
 * 使后续多通道编排无需直接依赖具体向量存储实现。</p>
 */
@Component
public class VectorRetrievalChannel implements RetrievalChannel {

    private final LongTermMemoryVectorStore longTermMemoryVectorStore;

    public VectorRetrievalChannel(LongTermMemoryVectorStore longTermMemoryVectorStore) {
        this.longTermMemoryVectorStore = longTermMemoryVectorStore;
    }

    @Override
    public List<ScoredDocument> retrieve(RetrievalQuery query) {
        // 1. 空查询或无效候选数不进入底层向量库，保持通道调用可安全降级。
        if (query == null || query.limit() <= 0) {
            return List.of();
        }

        // 2. 统一把既有长期知识命中映射为通道候选，保留原始来源和向量分数。
        return longTermMemoryVectorStore.search(query.tenantId(), query.query(), query.limit()).stream()
                .filter(Objects::nonNull)
                .map(this::toScoredDocument)
                .toList();
    }

    private ScoredDocument toScoredDocument(LongTermMemoryHit hit) {
        Map<String, Object> metadata = hit.metadata() == null ? Map.of() : hit.metadata();
        MemoryEntry entry = new MemoryEntry(
                hit.entryId(),
                hit.memoryLayer(),
                hit.memoryType(),
                hit.content(),
                metadata,
                hit.traceId(),
                hit.createdAt(),
                hit.sequence(),
                hit.retrievalSource()
        );
        return new ScoredDocument(entry, hit.vectorScore(), hit.retrievalSource());
    }
}
