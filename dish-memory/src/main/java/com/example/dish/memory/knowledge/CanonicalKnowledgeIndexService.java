package com.example.dish.memory.knowledge;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryWriteRequest;
import com.example.dish.memory.ingestion.KnowledgeChunker;
import com.example.dish.memory.storage.LongTermMemoryDocumentAssembler;
import org.springframework.stereotype.Service;

/**
 * 长期知识规范化写入服务。
 *
 * <p>领域切分和标准文档组装只在这里发生，provider 适配器只负责持久化标准文档。</p>
 */
@Service
public class CanonicalKnowledgeIndexService {

    private final KnowledgeIndexPort knowledgeIndexPort;
    private final LongTermMemoryDocumentAssembler documentAssembler;
    private final KnowledgeChunker knowledgeChunker = new KnowledgeChunker();

    public CanonicalKnowledgeIndexService(KnowledgeIndexPort knowledgeIndexPort,
                                          LongTermMemoryDocumentAssembler documentAssembler) {
        this.knowledgeIndexPort = knowledgeIndexPort;
        this.documentAssembler = documentAssembler;
    }

    public void index(MemoryWriteRequest request) {
        if (request == null || request.memoryLayer() != MemoryLayer.LONG_TERM_KNOWLEDGE) {
            return;
        }
        knowledgeIndexPort.upsert(knowledgeChunker.chunk(request).stream()
                .map(documentAssembler::toDocument)
                .toList());
    }
}
