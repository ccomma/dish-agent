package com.example.dish.memory.retrieval;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 基于相邻候选分数断崖的动态 TopK 选择器。
 */
@Component
public class DynamicTopKSelector {

    private static final double SCORE_DROP_RATIO = 0.5;

    public List<ScoredDocument> select(List<ScoredDocument> documents, int limit) {
        if (documents == null || documents.isEmpty() || limit <= 0) {
            return List.of();
        }
        int maxResults = Math.min(limit, documents.size());
        for (int index = 1; index < maxResults; index++) {
            double previousScore = documents.get(index - 1).score();
            double currentScore = documents.get(index).score();
            // 1. 前一候选有正分且后继分数骤降时，截断无关尾部候选。
            if (previousScore > 0.0 && currentScore / previousScore < SCORE_DROP_RATIO) {
                return List.copyOf(documents.subList(0, index));
            }
        }
        // 2. 无明显断崖时沿用调用方限制，保持现有 limit 契约。
        return List.copyOf(documents.subList(0, maxResults));
    }
}
