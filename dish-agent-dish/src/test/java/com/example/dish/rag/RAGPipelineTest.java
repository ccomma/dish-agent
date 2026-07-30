package com.example.dish.rag;

import com.example.dish.common.context.AgentContext;
import com.example.dish.rag.support.MemoryReadContextAdapter;
import dev.langchain4j.model.chat.ChatModel;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

class RAGPipelineTest {

    @Test
    void shouldGenerateFromCanonicalMemoryContext() throws Exception {
        AtomicReference<AgentContext> capturedContext = new AtomicReference<>();
        MemoryReadContextAdapter adapter = new MemoryReadContextAdapter() {
            @Override
            public String retrieveContext(String query, AgentContext context, int topK) {
                capturedContext.set(context);
                return "【参考信息】\n宫保鸡丁包含鸡肉和花生";
            }
        };
        RAGPipeline pipeline = new RAGPipeline();
        inject(pipeline, "memoryReadContextAdapter", adapter);
        inject(pipeline, "chatModel", new ChatModel() {
            @Override
            public String chat(String prompt) {
                return "宫保鸡丁的主要食材是鸡肉和花生。";
            }
        });
        AgentContext context = AgentContext.builder().sessionId("SESSION-1").storeId("STORE-1").traceId("trace-1").build();

        String answer = pipeline.answer("宫保鸡丁有什么食材", context);

        Assertions.assertEquals("宫保鸡丁的主要食材是鸡肉和花生。", answer);
        Assertions.assertSame(context, capturedContext.get());
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
