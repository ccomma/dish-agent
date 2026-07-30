package com.example.dish.memory.retrieval;

import java.util.List;

/**
 * 精排器扩展点。
 *
 * <p>生产级 cross-encoder 可在不改变检索主链契约的前提下实现该接口。</p>
 */
@FunctionalInterface
public interface FineReranker {

    List<ScoredDocument> rerank(RetrievalQuery query, List<ScoredDocument> documents);
}
