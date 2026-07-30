package com.example.dish.memory.retrieval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 融合后的级联排序与裁剪管道。
 */
@Component
public class RetrievalResultPipeline {

    private static final Logger log = LoggerFactory.getLogger(RetrievalResultPipeline.class);

    private final CoarseReranker coarseReranker;
    private final FineReranker fineReranker;
    private final DynamicTopKSelector dynamicTopKSelector;

    @Autowired
    public RetrievalResultPipeline(CoarseReranker coarseReranker,
                                   FineReranker fineReranker,
                                   DynamicTopKSelector dynamicTopKSelector) {
        this.coarseReranker = coarseReranker;
        this.fineReranker = fineReranker;
        this.dynamicTopKSelector = dynamicTopKSelector;
    }

    public List<ScoredDocument> process(RetrievalQuery query, List<ScoredDocument> documents) {
        // 1. 先做确定性的轻量粗排，避免精排器承担基础排序职责。
        List<ScoredDocument> coarseDocuments = coarseReranker.rerank(documents);
        List<ScoredDocument> fineDocuments = coarseDocuments;
        try {
            // 2. 精排器可按需替换为 cross-encoder；不可用时保留粗排结果。
            List<ScoredDocument> rerankedDocuments = fineReranker.rerank(query, coarseDocuments);
            if (rerankedDocuments != null) {
                fineDocuments = rerankedDocuments;
            }
        } catch (RuntimeException ex) {
            log.warn("fine reranker failed and coarse results were kept: message={}", ex.getMessage());
        }
        // 3. 最后按当前请求 limit 与分数分布裁剪上下文候选。
        return dynamicTopKSelector.select(fineDocuments, query.limit());
    }
}
