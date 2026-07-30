package com.example.dish.memory.retrieval;

import com.example.dish.memory.model.LongTermMemoryHit;
import com.example.dish.memory.model.MemoryEntry;
import com.example.dish.memory.storage.LongTermMemoryVectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 长期知识 BM25 召回通道。
 *
 * <p>当前使用 canonical 长期知识目录的内存 BM25 provider；
 * 后续 Elasticsearch provider 只需继续实现此通道边界。</p>
 */
@Component
public class Bm25RetrievalChannel implements RetrievalChannel {

    private final LongTermMemoryVectorStore longTermMemoryVectorStore;

    public Bm25RetrievalChannel(LongTermMemoryVectorStore longTermMemoryVectorStore) {
        this.longTermMemoryVectorStore = longTermMemoryVectorStore;
    }

    @Override
    public List<ScoredDocument> retrieve(RetrievalQuery query) {
        // 1. 无有效 query 时跳过 sparse 召回，交由其他可用通道继续处理。
        if (query == null || query.limit() <= 0) {
            return List.of();
        }

        // 2. 将 BM25 命中转换成统一候选，供融合和排序层复用。
        return longTermMemoryVectorStore.searchByKeyword(query.tenantId(), query.query(), query.limit()).stream()
                .filter(Objects::nonNull)
                .map(this::toScoredDocument)
                .toList();
    }

    private ScoredDocument toScoredDocument(LongTermMemoryHit hit) {
        Map<String, Object> metadata = hit.metadata() == null ? Map.of() : hit.metadata();
        MemoryEntry entry = new MemoryEntry(
                hit.entryId(), hit.memoryLayer(), hit.memoryType(), hit.content(), metadata,
                hit.traceId(), hit.createdAt(), hit.sequence(), hit.retrievalSource()
        );
        return new ScoredDocument(entry, hit.vectorScore(), hit.retrievalSource());
    }
}
