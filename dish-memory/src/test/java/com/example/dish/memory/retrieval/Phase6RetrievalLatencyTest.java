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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

class Phase6RetrievalLatencyTest {

    private LongTermMemoryVectorStore vectorStore;
    private RetrievalChannelOrchestrator orchestrator;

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
        orchestrator = new RetrievalChannelOrchestrator(List.of(
                new VectorRetrievalChannel(vectorStore), new Bm25RetrievalChannel(vectorStore)
        ));
    }

    @AfterEach
    void tearDown() {
        vectorStore.clearForTest();
    }

    @Test
    void shouldKeepInMemoryHybridP95WithinOneSecond() {
        List<Long> durations = new ArrayList<>();
        List<String> queries = List.of("宫保鸡丁 花生", "麻婆豆腐 豆腐", "退款 上桌");
        for (int index = 0; index < 100; index++) {
            long startedAt = System.nanoTime();
            orchestrator.retrieve(new RetrievalQuery("STORE-1", queries.get(index % queries.size()), 5));
            durations.add(System.nanoTime() - startedAt);
        }
        durations.sort(Long::compareTo);
        double p95Millis = durations.get((int) Math.ceil(durations.size() * 0.95) - 1) / 1_000_000.0;
        System.out.printf("Phase6 in-memory hybrid retrieval p95: %.3f ms%n", p95Millis);

        Assertions.assertTrue(p95Millis < 1_000.0, "in-memory fixed query-set P95 应低于 1 秒");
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
