package com.example.dish.memory.knowledge.elasticsearch;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Map;
import java.util.Set;

class ElasticsearchIndexContractTest {

    private static final Set<String> EXPECTED_FIELDS = Set.of(
            "entryId", "tenantId", "sessionId", "memoryType", "memoryLayer", "documentType",
            "content", "embedding", "metadata", "traceId", "createdAt", "sequence",
            "schemaVersion", "embeddingModel", "embeddingDimension");

    @Test
    void shouldKeepExecutableTemplateAlignedWithJavaContract() throws Exception {
        ElasticsearchIndexContract contract = new ElasticsearchIndexContract(
                "dish-memory-long-term-template-v1", "dish-memory-long-term-v001-*",
                "dish-memory-long-term-v001-000001", "dish-memory-long-term-read",
                "dish-memory-long-term-write", 1, "hash-embedding", 128, "standard");

        Map<String, Object> executableTemplate;
        try (InputStream input = getClass().getResourceAsStream(
                "/elasticsearch/dish-memory-long-term-template-v1.json")) {
            Assertions.assertNotNull(input, "应提供可直接执行的 template JSON");
            executableTemplate = new ObjectMapper().readValue(input, new TypeReference<>() { });
        }

        Assertions.assertEquals(contract.template(), executableTemplate);
        Map<String, Object> mappings = map(map(executableTemplate.get("template")).get("mappings"));
        Assertions.assertEquals("strict", mappings.get("dynamic"));
        Map<String, Object> properties = map(mappings.get("properties"));
        Assertions.assertEquals(EXPECTED_FIELDS, properties.keySet());
        Map<String, Object> embedding = map(properties.get("embedding"));
        Assertions.assertEquals("dense_vector", embedding.get("type"));
        Assertions.assertEquals(128, embedding.get("dims"));
        Assertions.assertEquals("hnsw", map(embedding.get("index_options")).get("type"));

        Map<String, Object> aliases = map(contract.initialIndexBody().get("aliases"));
        Assertions.assertTrue(aliases.containsKey("dish-memory-long-term-read"));
        Assertions.assertEquals(Boolean.TRUE,
                map(aliases.get("dish-memory-long-term-write")).get("is_write_index"));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }
}
