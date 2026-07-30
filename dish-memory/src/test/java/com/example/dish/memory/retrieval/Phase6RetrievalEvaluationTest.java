package com.example.dish.memory.retrieval;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryWriteRequest;
import com.example.dish.memory.storage.LongTermMemoryDocumentAssembler;
import com.example.dish.memory.storage.LongTermMemoryProviderRuntime;
import com.example.dish.memory.storage.LongTermMemoryVectorStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

class Phase6RetrievalEvaluationTest {

    private LongTermMemoryVectorStore vectorStore;

    @BeforeEach
    void setUp() throws Exception {
        vectorStore = new LongTermMemoryVectorStore();
        inject(vectorStore, "providerRuntime", new LongTermMemoryProviderRuntime());
        inject(vectorStore, "documentAssembler", new LongTermMemoryDocumentAssembler());
        Method init = LongTermMemoryVectorStore.class.getDeclaredMethod("init");
        init.setAccessible(true);
        init.invoke(vectorStore);
        index("dish-gongbao.md", "【宫保鸡丁】\n成分：鸡肉、花生\n做法：快速翻炒。");
        index("dish-mapo.md", "【麻婆豆腐】\n成分：豆腐、牛肉末\n做法：小火烧制。");
        index("policy-refund.md", "【退款规则】\n\n一、退菜规则\n菜品上桌前可退款。");
    }

    @AfterEach
    void tearDown() {
        vectorStore.clearForTest();
    }

    @Test
    void shouldReachPerfectMetricsOnPhaseSixFixedSmokeQuerySet() {
        RetrievalChannelOrchestrator orchestrator = new RetrievalChannelOrchestrator(List.of(
                new VectorRetrievalChannel(vectorStore),
                new Bm25RetrievalChannel(vectorStore)
        ));
        RetrievalQualityMetrics metrics = new RetrievalQualityEvaluator().evaluate(
                List.of(
                        new RetrievalEvaluationCase("宫保鸡丁 花生", List.of("dish-gongbao.md")),
                        new RetrievalEvaluationCase("麻婆豆腐 豆腐", List.of("dish-mapo.md")),
                        new RetrievalEvaluationCase("退款 上桌", List.of("policy-refund.md"))
                ),
                query -> orchestrator.retrieve(new RetrievalQuery("STORE-1", query, 5)).stream()
                        .map(document -> String.valueOf(document.entry().metadata().get("sourceFile")))
                        .toList(),
                5
        );

        Assertions.assertEquals(1.0, metrics.recallAtK());
        Assertions.assertEquals(1.0, metrics.meanReciprocalRank());
        Assertions.assertEquals(1.0, metrics.ndcgAtK());
        Assertions.assertEquals(3, metrics.sampleCount());
    }

    private void index(String sourceFile, String content) {
        vectorStore.index(new MemoryWriteRequest(
                "GLOBAL", "KNOWLEDGE", MemoryLayer.LONG_TERM_KNOWLEDGE, "knowledge", content,
                Map.of("sourceFile", sourceFile), "trace-1"
        ));
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
