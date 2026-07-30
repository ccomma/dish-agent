package com.example.dish.rag.support;

import com.example.dish.common.context.AgentContext;
import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryReadRequest;
import com.example.dish.control.memory.model.MemoryReadResult;
import com.example.dish.control.memory.service.MemoryReadService;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * 业务 RAG 对共享记忆检索结果的上下文适配层。
 *
 * <p>该类只负责按当前业务查询调用 `dish-memory` 并拼装 prompt context，
 * 不维护本地向量库、召回策略或独立检索 DTO。Gateway 写入 AgentContext 的 memory
 * 仅用于控制面预览，不作为业务回答上下文复用。</p>
 */
@Component
public class MemoryReadContextAdapter {

    @DubboReference(check = false, timeout = 5000, retries = 0)
    private MemoryReadService memoryReadService;

    public String retrieveContext(String query, AgentContext context, int topK) {
        // 1. 使用当前业务查询读取长期知识；reflection 扩写后会以新查询再次进入这里。
        String tenantId = StringUtils.defaultIfBlank(context != null ? context.getStoreId() : null, "GLOBAL");
        String sessionId = StringUtils.defaultIfBlank(context != null ? context.getSessionId() : null, "RAG");
        String traceId = StringUtils.defaultIfBlank(context != null ? context.getTraceId() : null,
                "TRACE-RAG-" + UUID.randomUUID());
        MemoryReadResult result = memoryReadService.read(new MemoryReadRequest(
                tenantId,
                sessionId,
                query,
                List.of(MemoryLayer.LONG_TERM_KNOWLEDGE),
                topK,
                traceId
        ));
        return assembleContext(result != null ? result.snippets() : List.of());
    }

    private String assembleContext(List<String> snippets) {
        StringBuilder context = new StringBuilder("【参考信息】\n\n");
        if (snippets == null || snippets.isEmpty()) {
            return context.append("未找到直接相关的参考信息。\n").toString();
        }
        for (String snippet : snippets) {
            context.append("─".repeat(40)).append('\n');
            context.append(snippet).append("\n\n");
        }
        return context.toString();
    }
}
