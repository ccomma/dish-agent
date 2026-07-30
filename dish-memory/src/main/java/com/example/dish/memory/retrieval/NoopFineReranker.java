package com.example.dish.memory.retrieval;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 默认精排降级实现。
 *
 * <p>cross-encoder 未配置时原样返回粗排结果，保证精排扩展点不会中断主链。</p>
 */
@Component
public class NoopFineReranker implements FineReranker {

    @Override
    public List<ScoredDocument> rerank(RetrievalQuery query, List<ScoredDocument> documents) {
        return documents == null ? List.of() : List.copyOf(documents);
    }
}
