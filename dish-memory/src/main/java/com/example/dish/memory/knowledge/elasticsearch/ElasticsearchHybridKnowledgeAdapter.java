package com.example.dish.memory.knowledge.elasticsearch;

import com.example.dish.memory.knowledge.HybridKnowledgeRetrievalPort;
import com.example.dish.memory.knowledge.KnowledgeIndexPort;
import com.example.dish.memory.knowledge.KnowledgeSearchHit;
import com.example.dish.memory.knowledge.KnowledgeSearchQuery;
import com.example.dish.memory.model.LongTermMemoryDocument;
import com.example.dish.memory.model.MemoryEntry;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.embedding.EmbeddingModel;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Elasticsearch 长期知识适配器。
 *
 * <p>该实现用一个 top-level query + knn 请求让 ES 原生 BM25 与向量分数相加，
 * 不依赖 ES 原生 RRF，也不把 ES DSL 泄漏到领域端口。</p>
 */
public class ElasticsearchHybridKnowledgeAdapter implements KnowledgeIndexPort, HybridKnowledgeRetrievalPort {

    private static final String GLOBAL_TENANT = "GLOBAL";

    private final ElasticsearchTransport transport;
    private final EmbeddingModel embeddingModel;
    private final ElasticsearchIndexContract indexContract;
    private final int vectorK;
    private final int numCandidates;
    private final double lexicalBoost;
    private final double vectorBoost;

    public ElasticsearchHybridKnowledgeAdapter(ElasticsearchTransport transport,
                                                EmbeddingModel embeddingModel,
                                                ElasticsearchIndexContract indexContract,
                                                int vectorK,
                                                int numCandidates,
                                                double lexicalBoost,
                                                double vectorBoost) {
        this.transport = transport;
        this.embeddingModel = embeddingModel;
        this.indexContract = indexContract;
        if (embeddingModel.dimension() != indexContract.embeddingDimension()) {
            throw new IllegalArgumentException("embedding model 维度与索引合同不一致，model="
                    + embeddingModel.dimension() + ", index=" + indexContract.embeddingDimension());
        }
        if (vectorK <= 0 || numCandidates < vectorK || numCandidates > 10_000) {
            throw new IllegalArgumentException("必须满足 0 < k <= numCandidates <= 10000");
        }
        this.vectorK = vectorK;
        this.numCandidates = numCandidates;
        this.lexicalBoost = lexicalBoost;
        this.vectorBoost = vectorBoost;
    }

    @Override
    public void upsert(List<LongTermMemoryDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }
        List<ElasticsearchBulkOperation> operations = new ArrayList<>();
        for (LongTermMemoryDocument document : documents) {
            if (document != null) {
                operations.add(new ElasticsearchBulkOperation(document.id(), toIndexDocument(document)));
            }
        }
        if (!operations.isEmpty()) {
            transport.bulk(indexContract.writeAlias(), List.copyOf(operations));
        }
    }

    @Override
    public List<KnowledgeSearchHit> search(KnowledgeSearchQuery query) {
        if (query == null || query.query() == null || query.query().isBlank() || query.limit() <= 0) {
            return List.of();
        }
        Map<String, Object> response = transport.search(indexContract.readAlias(), searchBody(query));
        return toHits(response);
    }

    private Map<String, Object> searchBody(KnowledgeSearchQuery query) {
        List<Map<String, Object>> filters = visibilityFilters(query);
        Map<String, Object> boolQuery = new LinkedHashMap<>();
        boolQuery.put("must", List.of(Map.of("match", Map.of("content", Map.of(
                "query", query.query(), "boost", lexicalBoost)))));
        boolQuery.put("filter", filters);

        Map<String, Object> knn = new LinkedHashMap<>();
        knn.put("field", "embedding");
        knn.put("query_vector", vector(embeddingModel.embed(query.query()).content()));
        knn.put("k", Math.min(numCandidates, Math.max(query.limit(), vectorK)));
        knn.put("num_candidates", numCandidates);
        knn.put("boost", vectorBoost);
        knn.put("filter", Map.of("bool", Map.of("filter", filters)));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("size", query.limit());
        body.put("query", Map.of("bool", boolQuery));
        body.put("knn", knn);
        return body;
    }

    private List<Map<String, Object>> visibilityFilters(KnowledgeSearchQuery query) {
        List<Map<String, Object>> filters = new ArrayList<>();
        filters.add(Map.of("term", Map.of("memoryLayer", "LONG_TERM_KNOWLEDGE")));
        if (query.tenantId() != null && !query.tenantId().isBlank()) {
            filters.add(Map.of("bool", Map.of(
                    "should", List.of(
                            Map.of("term", Map.of("tenantId", query.tenantId())),
                            Map.of("term", Map.of("tenantId", GLOBAL_TENANT))),
                    "minimum_should_match", 1)));
        }
        query.metadataFilters().forEach((key, value) -> {
            String field = "documentType".equals(key) ? "documentType" : "metadata." + key;
            filters.add(Map.of("term", Map.of(field, value)));
        });
        return List.copyOf(filters);
    }

    private Map<String, Object> toIndexDocument(LongTermMemoryDocument document) {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("entryId", document.id());
        source.put("tenantId", document.tenantId());
        source.put("sessionId", document.sessionId());
        source.put("memoryType", document.memoryType());
        source.put("memoryLayer", document.memoryLayer().name());
        source.put("documentType", documentType(document.metadata()));
        source.put("content", document.content());
        source.put("embedding", vector(embeddingModel.embed(document.content()).content()));
        source.put("metadata", document.metadata());
        source.put("traceId", document.traceId());
        source.put("createdAt", document.createdAt().toString());
        source.put("sequence", document.sequence());
        source.put("schemaVersion", indexContract.schemaVersion());
        source.put("embeddingModel", indexContract.embeddingModel());
        source.put("embeddingDimension", indexContract.embeddingDimension());
        return source;
    }

    private String documentType(Map<String, Object> metadata) {
        Object value = metadata == null ? null : metadata.get("documentType");
        if (value == null || String.valueOf(value).isBlank()) {
            return "generic";
        }
        String normalized = String.valueOf(value).trim().toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "menu", "recipe", "policy", "faq", "generic" -> normalized;
            default -> "generic";
        };
    }

    @SuppressWarnings("unchecked")
    private List<KnowledgeSearchHit> toHits(Map<String, Object> response) {
        Object hitsNode = response == null ? null : response.get("hits");
        if (!(hitsNode instanceof Map<?, ?> hitsMap)
                || !(hitsMap.get("hits") instanceof List<?> rawHits)
                || rawHits.isEmpty()) {
            return List.of();
        }
        double maxScore = rawHits.stream()
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .mapToDouble(hit -> number(hit.get("_score")))
                .max().orElse(1.0);
        double denominator = maxScore > 0.0 ? maxScore : 1.0;
        List<KnowledgeSearchHit> result = new ArrayList<>();
        for (Object rawHit : rawHits) {
            if (!(rawHit instanceof Map<?, ?> hit) || !(hit.get("_source") instanceof Map<?, ?> rawSource)) {
                continue;
            }
            Map<String, Object> source = (Map<String, Object>) rawSource;
            double rawScore = number(hit.get("_score"));
            MemoryEntry entry = new MemoryEntry(
                    string(source.get("entryId")),
                    com.example.dish.control.memory.model.MemoryLayer.LONG_TERM_KNOWLEDGE,
                    string(source.get("memoryType")),
                    string(source.get("content")),
                    source.get("metadata") instanceof Map<?, ?> metadata ? (Map<String, Object>) metadata : Map.of(),
                    string(source.get("traceId")),
                    parseInstant(source.get("createdAt")),
                    ((Number) source.getOrDefault("sequence", 0L)).longValue(),
                    "elasticsearch-hybrid");
            result.add(new KnowledgeSearchHit(entry, rawScore / denominator,
                    "elasticsearch-hybrid", Map.of("elasticsearchScore", rawScore)));
        }
        return List.copyOf(result);
    }

    private List<Float> vector(Embedding embedding) {
        float[] values = embedding.vector();
        List<Float> vector = new ArrayList<>(values.length);
        for (float value : values) {
            vector.add(value);
        }
        return vector;
    }

    private double number(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0;
    }

    private String string(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Instant parseInstant(Object value) {
        return value == null ? Instant.EPOCH : Instant.parse(String.valueOf(value));
    }
}
