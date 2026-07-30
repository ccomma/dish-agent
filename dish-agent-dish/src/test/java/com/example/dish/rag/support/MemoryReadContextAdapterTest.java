package com.example.dish.rag.support;

import com.example.dish.common.context.AgentContext;
import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryReadRequest;
import com.example.dish.control.memory.model.MemoryReadResult;
import com.example.dish.control.memory.service.MemoryReadService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

class MemoryReadContextAdapterTest {

    @Test
    void shouldReadCanonicalKnowledgeWithContextTraceId() throws Exception {
        AtomicReference<MemoryReadRequest> capturedRequest = new AtomicReference<>();
        MemoryReadService readService = request -> {
            capturedRequest.set(request);
            return new MemoryReadResult(List.of("宫保鸡丁包含鸡肉和花生"), "vector+bm25", true, List.of());
        };
        MemoryReadContextAdapter adapter = new MemoryReadContextAdapter();
        inject(adapter, "memoryReadService", readService);
        AgentContext context = AgentContext.builder()
                .storeId("STORE-1")
                .sessionId("SESSION-1")
                .traceId("trace-1")
                .build();

        String retrievalContext = adapter.retrieveContext("宫保鸡丁", context, 3);

        Assertions.assertTrue(retrievalContext.contains("宫保鸡丁包含鸡肉和花生"));
        Assertions.assertEquals("STORE-1", capturedRequest.get().tenantId());
        Assertions.assertEquals("SESSION-1", capturedRequest.get().sessionId());
        Assertions.assertEquals("trace-1", capturedRequest.get().traceId());
        Assertions.assertEquals(List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), capturedRequest.get().memoryLayers());
    }

    @Test
    void shouldIgnoreGatewayPreviewAndReadCanonicalBusinessKnowledge() throws Exception {
        MemoryReadContextAdapter adapter = new MemoryReadContextAdapter();
        AtomicReference<MemoryReadRequest> capturedRequest = new AtomicReference<>();
        MemoryReadService readService = request -> {
            capturedRequest.set(request);
            return new MemoryReadResult(List.of("业务查询命中的宫保鸡丁知识"), "vector+bm25", true, List.of());
        };
        inject(adapter, "memoryReadService", readService);
        AgentContext context = AgentContext.builder()
                .storeId("STORE-1")
                .sessionId("SESSION-1")
                .traceId("trace-1")
                .memoryHit(true)
                .memorySnippets(List.of("Gateway 预取到的宫保鸡丁知识"))
                .build();

        String retrievalContext = adapter.retrieveContext("宫保鸡丁", context, 3);

        Assertions.assertTrue(retrievalContext.contains("业务查询命中的宫保鸡丁知识"));
        Assertions.assertFalse(retrievalContext.contains("Gateway 预取到的宫保鸡丁知识"));
        Assertions.assertEquals("宫保鸡丁", capturedRequest.get().query());
        Assertions.assertEquals(List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), capturedRequest.get().memoryLayers());
    }

    @Test
    void shouldReadAgainForExpandedReflectionQuery() throws Exception {
        List<MemoryReadRequest> capturedRequests = new ArrayList<>();
        MemoryReadService readService = request -> {
            capturedRequests.add(request);
            return new MemoryReadResult(List.of("命中：" + request.query()), "vector+bm25", true, List.of());
        };
        MemoryReadContextAdapter adapter = new MemoryReadContextAdapter();
        inject(adapter, "memoryReadService", readService);
        AgentContext context = AgentContext.builder()
                .storeId("STORE-1")
                .sessionId("SESSION-1")
                .traceId("trace-reflection")
                .memoryHit(true)
                .memorySnippets(List.of("Gateway 控制面 preview"))
                .build();

        adapter.retrieveContext("宫保鸡丁是什么", context, 3);
        adapter.retrieveContext("宫保鸡丁是什么，请补充菜品知识、关键规则和可执行建议", context, 3);

        Assertions.assertEquals(2, capturedRequests.size());
        Assertions.assertEquals("宫保鸡丁是什么", capturedRequests.get(0).query());
        Assertions.assertEquals("宫保鸡丁是什么，请补充菜品知识、关键规则和可执行建议", capturedRequests.get(1).query());
        Assertions.assertEquals("trace-reflection", capturedRequests.get(0).traceId());
        Assertions.assertEquals("trace-reflection", capturedRequests.get(1).traceId());
        Assertions.assertEquals(List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), capturedRequests.get(0).memoryLayers());
        Assertions.assertEquals(List.of(MemoryLayer.LONG_TERM_KNOWLEDGE), capturedRequests.get(1).memoryLayers());
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
