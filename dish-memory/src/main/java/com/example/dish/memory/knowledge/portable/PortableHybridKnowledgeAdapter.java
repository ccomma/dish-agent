package com.example.dish.memory.knowledge.portable;

import com.example.dish.memory.knowledge.HybridKnowledgeRetrievalPort;
import com.example.dish.memory.knowledge.KnowledgeIndexPort;
import com.example.dish.memory.knowledge.KnowledgeSearchHit;
import com.example.dish.memory.knowledge.KnowledgeSearchQuery;
import com.example.dish.memory.model.LongTermMemoryDocument;
import com.example.dish.memory.retrieval.RetrievalChannelOrchestrator;
import com.example.dish.memory.retrieval.RetrievalQuery;
import com.example.dish.memory.storage.LongTermMemoryVectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 可移植长期知识适配器。
 *
 * <p>内部保留 BM25 与 dense provider 两条独立通道，并由应用层 RRF 形成最终相关性。</p>
 */
@Component
@ConditionalOnProperty(name = "memory.long-term.search-provider", havingValue = "portable", matchIfMissing = true)
public class PortableHybridKnowledgeAdapter implements KnowledgeIndexPort, HybridKnowledgeRetrievalPort {

    private final LongTermMemoryVectorStore vectorStore;
    private final RetrievalChannelOrchestrator retrievalOrchestrator;

    public PortableHybridKnowledgeAdapter(LongTermMemoryVectorStore vectorStore,
                                          RetrievalChannelOrchestrator retrievalOrchestrator) {
        this.vectorStore = vectorStore;
        this.retrievalOrchestrator = retrievalOrchestrator;
    }

    @Override
    public void upsert(List<LongTermMemoryDocument> documents) {
        vectorStore.upsert(documents);
    }

    @Override
    public List<KnowledgeSearchHit> search(KnowledgeSearchQuery query) {
        if (query == null || query.limit() <= 0) {
            return List.of();
        }
        return retrievalOrchestrator.retrieve(new RetrievalQuery(
                        query.tenantId(), query.query(), query.limit(), query.metadataFilters())).stream()
                .map(document -> new KnowledgeSearchHit(
                        document.entry(),
                        document.score(),
                        document.retrievalSource(),
                        Map.of("applicationRrf", document.score())))
                .toList();
    }
}
