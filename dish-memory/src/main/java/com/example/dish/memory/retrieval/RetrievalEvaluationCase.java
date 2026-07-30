package com.example.dish.memory.retrieval;

import java.util.List;

/**
 * 离线检索评测样本。
 */
public record RetrievalEvaluationCase(String query, List<String> relevantDocumentIds) {

    public RetrievalEvaluationCase {
        relevantDocumentIds = relevantDocumentIds == null ? List.of() : List.copyOf(relevantDocumentIds);
    }
}
