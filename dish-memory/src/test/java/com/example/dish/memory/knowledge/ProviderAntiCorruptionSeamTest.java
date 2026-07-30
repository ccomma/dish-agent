package com.example.dish.memory.knowledge;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

class ProviderAntiCorruptionSeamTest {

    @Test
    void shouldExposeTwoProviderNeutralDeepInterfaces() throws Exception {
        Class<?> indexPort = load("com.example.dish.memory.knowledge.KnowledgeIndexPort");
        Class<?> retrievalPort = load("com.example.dish.memory.knowledge.HybridKnowledgeRetrievalPort");

        Assertions.assertTrue(indexPort.isInterface());
        Assertions.assertTrue(retrievalPort.isInterface());
        Assertions.assertEquals(1, indexPort.getDeclaredMethods().length);
        Assertions.assertEquals(1, retrievalPort.getDeclaredMethods().length);
        Assertions.assertTrue(Arrays.stream(indexPort.getDeclaredMethods()).allMatch(this::isProviderNeutral));
        Assertions.assertTrue(Arrays.stream(retrievalPort.getDeclaredMethods()).allMatch(this::isProviderNeutral));

        Class<?> portableAdapter = load("com.example.dish.memory.knowledge.portable.PortableHybridKnowledgeAdapter");
        Class<?> elasticsearchAdapter = load("com.example.dish.memory.knowledge.elasticsearch.ElasticsearchHybridKnowledgeAdapter");
        Assertions.assertTrue(indexPort.isAssignableFrom(portableAdapter));
        Assertions.assertTrue(retrievalPort.isAssignableFrom(portableAdapter));
        Assertions.assertTrue(indexPort.isAssignableFrom(elasticsearchAdapter));
        Assertions.assertTrue(retrievalPort.isAssignableFrom(elasticsearchAdapter));
    }

    private Class<?> load(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException ex) {
            Assertions.fail("缺少 provider 防腐 interface: " + className);
            throw new IllegalStateException(ex);
        }
    }

    private boolean isProviderNeutral(java.lang.reflect.Method method) {
        return providerNeutral(method.getReturnType())
                && Arrays.stream(method.getParameterTypes()).allMatch(this::providerNeutral);
    }

    private boolean providerNeutral(Class<?> type) {
        String name = type.getName();
        return !name.startsWith("co.elastic")
                && !name.startsWith("org.elasticsearch")
                && !name.startsWith("dev.langchain4j")
                && !name.startsWith("io.milvus");
    }
}
