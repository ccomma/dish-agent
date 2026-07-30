package com.example.dish.memory.knowledge;

import java.util.List;

/**
 * 长期知识混合检索 seam。
 * Adapter 返回已经完成 provider 内部融合的 relevance 排名。
 */
public interface HybridKnowledgeRetrievalPort {

    List<KnowledgeSearchHit> search(KnowledgeSearchQuery query);
}
