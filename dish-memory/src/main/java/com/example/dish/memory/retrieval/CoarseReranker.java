package com.example.dish.memory.retrieval;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * 轻量粗排器。
 *
 * <p>当前按融合分数和新近度稳定排序，为后续业务权重、时效规则等轻量信号留出落点。</p>
 */
@Component
public class CoarseReranker {

    public List<ScoredDocument> rerank(List<ScoredDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }
        return documents.stream()
                .sorted(Comparator.comparingDouble(ScoredDocument::score).reversed()
                        .thenComparing(document -> document.entry().sequence(), Comparator.reverseOrder()))
                .toList();
    }
}
