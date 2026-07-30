package com.example.dish.memory.retrieval;

import java.util.List;

/**
 * 统一召回通道边界。
 *
 * <p>每个通道只负责产生带来源和分数的候选文档，
 * 不承担跨通道融合、最终排序或业务上下文拼装。</p>
 */
public interface RetrievalChannel {

    List<ScoredDocument> retrieve(RetrievalQuery query);
}
