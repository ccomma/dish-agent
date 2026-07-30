package com.example.dish.memory.retrieval;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/**
 * 离线检索质量评测器。
 * 使用固定人工标注的相关文档集合计算 Recall@K、MRR 与 NDCG@K，
 * 不依赖具体 provider，方便对比向量、双路和降级模式。
 */
@Component
public class RetrievalQualityEvaluator {

    public RetrievalQualityMetrics evaluate(List<RetrievalEvaluationCase> cases,
                                            Function<String, List<String>> retriever,
                                            int topK) {
        if (cases == null || cases.isEmpty() || retriever == null || topK <= 0) {
            return new RetrievalQualityMetrics(0.0, 0.0, 0.0, 0);
        }
        double recall = 0.0;
        double reciprocalRank = 0.0;
        double ndcg = 0.0;
        for (RetrievalEvaluationCase evaluationCase : cases) {
            List<String> rankedIds = retriever.apply(evaluationCase.query());
            List<String> topResults = rankedIds == null ? List.of() : rankedIds.stream().limit(topK).toList();
            long relevantHits = topResults.stream().filter(evaluationCase.relevantDocumentIds()::contains).count();
            recall += evaluationCase.relevantDocumentIds().isEmpty()
                    ? 1.0
                    : (double) relevantHits / evaluationCase.relevantDocumentIds().size();
            reciprocalRank += reciprocalRank(topResults, evaluationCase.relevantDocumentIds());
            ndcg += ndcg(topResults, evaluationCase.relevantDocumentIds(), topK);
        }
        int sampleCount = cases.size();
        return new RetrievalQualityMetrics(recall / sampleCount, reciprocalRank / sampleCount, ndcg / sampleCount, sampleCount);
    }

    private double reciprocalRank(List<String> rankedIds, List<String> relevantIds) {
        for (int index = 0; index < rankedIds.size(); index++) {
            if (relevantIds.contains(rankedIds.get(index))) {
                return 1.0 / (index + 1);
            }
        }
        return 0.0;
    }

    private double ndcg(List<String> rankedIds, List<String> relevantIds, int topK) {
        double dcg = 0.0;
        for (int index = 0; index < rankedIds.size(); index++) {
            if (relevantIds.contains(rankedIds.get(index))) {
                dcg += 1.0 / log2(index + 2);
            }
        }
        double idealDcg = 0.0;
        for (int index = 0; index < Math.min(topK, relevantIds.size()); index++) {
            idealDcg += 1.0 / log2(index + 2);
        }
        return idealDcg == 0.0 ? 1.0 : dcg / idealDcg;
    }

    private double log2(int value) {
        return Math.log(value) / Math.log(2.0);
    }
}
