package com.example.dish.memory.knowledge.elasticsearch;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.memory.knowledge.KnowledgeSearchQuery;
import com.example.dish.memory.model.LongTermMemoryDocument;
import com.example.dish.memory.support.HashEmbeddingModel;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.time.Instant;

class ElasticsearchHybridKnowledgeAdapterTest {

    private final ElasticsearchIndexContract contract = new ElasticsearchIndexContract(
            "dish-memory-long-term-template-v1", "dish-memory-long-term-v001-*",
            "dish-memory-long-term-v001-000001", "dish-memory-long-term-read",
            "dish-memory-long-term-write", 1, "hash-embedding", 32, "standard");

    @Test
    void shouldUseOneMatchAndKnnRequestWithTheSameVisibilityFilters() {
        CapturingTransport transport = new CapturingTransport();
        ElasticsearchHybridKnowledgeAdapter adapter = new ElasticsearchHybridKnowledgeAdapter(
                transport, new HashEmbeddingModel(8), contract, 20, 100, 0.4, 0.6);

        adapter.search(new KnowledgeSearchQuery(
                "tenant-a", "退款规则", 5, Map.of("documentType", "policy")));

        Assertions.assertEquals("dish-memory-long-term-read", transport.searchIndex);
        Map<String, Object> body = transport.searchBody;
        Assertions.assertEquals(5, body.get("size"));
        Assertions.assertTrue(body.containsKey("query"));
        Assertions.assertTrue(body.containsKey("knn"));
        Assertions.assertFalse(body.containsKey("rrf"));

        Map<String, Object> knn = map(body.get("knn"));
        Assertions.assertEquals("embedding", knn.get("field"));
        Assertions.assertEquals(20, knn.get("k"));
        Assertions.assertEquals(100, knn.get("num_candidates"));
        Assertions.assertEquals(0.6, knn.get("boost"));
        Assertions.assertTrue(knn.containsKey("filter"));

        Map<String, Object> query = map(body.get("query"));
        Map<String, Object> bool = map(query.get("bool"));
        Map<String, Object> must = map(((List<?>) bool.get("must")).get(0));
        Map<String, Object> match = map(must.get("match"));
        Map<String, Object> content = map(match.get("content"));
        Assertions.assertEquals("退款规则", content.get("query"));
        Assertions.assertEquals(0.4, content.get("boost"));

        String request = body.toString();
        Assertions.assertTrue(request.contains("tenant-a"));
        Assertions.assertTrue(request.contains("GLOBAL"));
        Assertions.assertTrue(request.contains("LONG_TERM_KNOWLEDGE"));
        Assertions.assertTrue(request.contains("documentType"));
        Assertions.assertFalse(request.contains("metadata.documentType"));
    }

    @Test
    void shouldCreateDenseVectorMappingAndMapNormalizedHybridHits() {
        CapturingTransport transport = new CapturingTransport();
        ElasticsearchHybridKnowledgeAdapter adapter = new ElasticsearchHybridKnowledgeAdapter(
                transport, new HashEmbeddingModel(8), contract, 20, 100, 0.4, 0.6);
        LongTermMemoryDocument document = new LongTermMemoryDocument(
                "entry-1", "tenant-a", "session-a", "policy", MemoryLayer.LONG_TERM_KNOWLEDGE,
                "退款处理", Map.of("documentType", "policy"), "trace-1",
                Instant.parse("2026-07-30T00:00:00Z"), 7L);

        adapter.upsert(List.of(document));

        Assertions.assertEquals("dish-memory-long-term-write", transport.bulkIndex);
        Assertions.assertEquals(1, transport.bulkOperations.size());
        ElasticsearchBulkOperation operation = transport.bulkOperations.get(0);
        Assertions.assertEquals("entry-1", operation.id());
        Map<String, Object> source = operation.source();
        Assertions.assertEquals("entry-1", source.get("entryId"));
        Assertions.assertEquals("policy", source.get("documentType"));
        Assertions.assertEquals(1, source.get("schemaVersion"));
        Assertions.assertEquals("hash-embedding", source.get("embeddingModel"));
        Assertions.assertEquals(32, source.get("embeddingDimension"));
        Assertions.assertEquals(32, ((List<?>) source.get("embedding")).size());

        Map<String, Object> secondSource = new LinkedHashMap<>(source);
        secondSource.put("entryId", "entry-2");
        transport.response = Map.of("hits", Map.of("hits", List.of(
                Map.of("_score", 5.0, "_source", source),
                Map.of("_score", 2.5, "_source", secondSource)
        )));
        var hits = adapter.search(new KnowledgeSearchQuery("tenant-a", "风机故障", 5, Map.of()));

        Assertions.assertEquals(2, hits.size());
        Assertions.assertEquals(1.0, hits.get(0).relevanceScore(), 0.0001);
        Assertions.assertEquals(0.5, hits.get(1).relevanceScore(), 0.0001);
        Assertions.assertEquals("elasticsearch-hybrid", hits.get(0).retrievalSource());
    }

    @Test
    void shouldRejectEmbeddingModelThatDoesNotMatchIndexContract() {
        ElasticsearchIndexContract mismatched = new ElasticsearchIndexContract(
                "template", "index-*", "index-000001", "read", "write",
                1, "hash-embedding", 128, "standard");

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ElasticsearchHybridKnowledgeAdapter(
                        new CapturingTransport(), new HashEmbeddingModel(32), mismatched,
                        20, 100, 0.4, 0.6));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    private static final class CapturingTransport implements ElasticsearchTransport {
        private Map<String, Object> searchBody = new LinkedHashMap<>();
        private String searchIndex;
        private String bulkIndex;
        private List<ElasticsearchBulkOperation> bulkOperations = List.of();
        private Map<String, Object> response = Map.of("hits", Map.of("hits", List.of()));

        @Override
        public void bulk(String writeAlias, List<ElasticsearchBulkOperation> operations) {
            bulkIndex = writeAlias;
            bulkOperations = operations;
        }

        @Override
        public Map<String, Object> search(String index, Map<String, Object> body) {
            searchIndex = index;
            searchBody = body;
            return response;
        }
    }
}
