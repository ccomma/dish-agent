package com.example.dish.memory.retrieval;

/**
 * 固定 query-set 的检索质量指标。
 */
public record RetrievalQualityMetrics(double recallAtK, double meanReciprocalRank, double ndcgAtK, int sampleCount) {
}
