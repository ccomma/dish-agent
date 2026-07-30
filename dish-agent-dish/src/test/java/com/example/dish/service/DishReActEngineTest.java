package com.example.dish.service;

import com.example.dish.common.classifier.IntentType;
import com.example.dish.common.context.AgentContext;
import com.example.dish.rag.RAGPipeline;
import com.example.dish.service.support.DishReflectionSupport;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

class DishReActEngineTest {

    @Test
    void shouldExecuteExpandedQueryWhenReflectionRequestsRetry() throws Exception {
        List<String> capturedQueries = new ArrayList<>();
        RAGPipeline pipeline = new RAGPipeline() {
            @Override
            public String answer(String question, AgentContext agentContext) {
                capturedQueries.add(question);
                return capturedQueries.size() == 1
                        ? "未找到直接相关信息。"
                        : "宫保鸡丁通常包含鸡肉、花生和辣椒，并具有酸甜微辣的风味。";
            }
        };
        DishReActEngine engine = new DishReActEngine();
        inject(engine, "ragPipeline", pipeline);
        inject(engine, "dishReflectionSupport", new DishReflectionSupport());
        AgentContext context = AgentContext.builder()
                .sessionId("SESSION-1")
                .intent(IntentType.DISH_QUESTION)
                .metadata(Map.of("enableReflection", true))
                .build();

        engine.execute("宫保鸡丁是什么", context);

        Assertions.assertEquals(List.of(
                "宫保鸡丁是什么",
                "宫保鸡丁是什么，包括做法、配料、口味、营养等"
        ), capturedQueries);
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
