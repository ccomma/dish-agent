package com.example.dish.memory.retrieval;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

class RetrievalQualityEvaluatorTest {

    @Test
    void shouldCalculateRecallMrrAndNdcgFromFixedQuerySet() {
        RetrievalQualityMetrics metrics = new RetrievalQualityEvaluator().evaluate(
                List.of(
                        new RetrievalEvaluationCase("宫保鸡丁", List.of("dish-gongbao")),
                        new RetrievalEvaluationCase("退款规则", List.of("policy-refund"))
                ),
                query -> "宫保鸡丁".equals(query)
                        ? List.of("dish-gongbao", "policy-refund")
                        : List.of("other", "policy-refund"),
                5
        );

        Assertions.assertEquals(1.0, metrics.recallAtK());
        Assertions.assertEquals(0.75, metrics.meanReciprocalRank());
        Assertions.assertEquals((1.0 + 1.0 / Math.log(3) * Math.log(2)) / 2, metrics.ndcgAtK(), 0.0001);
        Assertions.assertEquals(2, metrics.sampleCount());
    }
}
