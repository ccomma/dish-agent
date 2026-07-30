package com.example.dish.memory.knowledge;

import com.example.dish.memory.model.LongTermMemoryDocument;

import java.util.List;

/**
 * Canonical 长期知识写入 seam。
 * Adapter 必须按文档稳定 ID 执行幂等 upsert，不向调用方暴露具体存储产品类型。
 */
public interface KnowledgeIndexPort {

    void upsert(List<LongTermMemoryDocument> documents);
}
