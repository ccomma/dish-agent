package com.example.dish.gateway.conversation;

import com.example.dish.common.context.AgentContext;
import com.example.dish.common.contract.RoutingDecision;
import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryWriteRequest;
import com.example.dish.control.memory.service.MemoryWriteService;
import com.example.dish.gateway.dto.GatewayResponse;
import org.apache.dubbo.config.annotation.DubboReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 对话轮次写入器。
 * 将每次有效请求的解析结果和响应摘要写入短期会话记忆，写入失败不覆盖业务响应。
 */
@Component
public class ConversationTurnWriter {

    private static final Logger log = LoggerFactory.getLogger(ConversationTurnWriter.class);

    @DubboReference(timeout = 5000, retries = 0, check = false)
    private MemoryWriteService memoryWriteService;

    @Value("${conversation.turn.max-content-length:512}")
    private int maxContentLength = 512;

    public ConversationTurnWriter() {
    }

    ConversationTurnWriter(MemoryWriteService memoryWriteService, int maxContentLength) {
        this.memoryWriteService = memoryWriteService;
        this.maxContentLength = maxContentLength;
    }

    public void write(RoutingDecision routing, GatewayResponse response, String traceId) {
        if (routing == null || routing.context() == null || response == null || memoryWriteService == null) {
            return;
        }
        AgentContext context = routing.context();
        if (isBlank(context.getStoreId()) || isBlank(context.getSessionId())) {
            return;
        }

        MemoryWriteRequest request = new MemoryWriteRequest(
                context.getStoreId(),
                context.getSessionId(),
                MemoryLayer.SHORT_TERM_SESSION,
                "dialogue_turn",
                boundedContent(context.getUserInput(), response.getContent()),
                metadata(routing, response, traceId),
                traceId
        );
        try {
            if (!memoryWriteService.write(request)) {
                log.warn("conversation turn write rejected: sessionId={}, traceId={}",
                        context.getSessionId(), traceId);
            }
        } catch (Exception ex) {
            log.warn("conversation turn write failed: sessionId={}, traceId={}, message={}",
                    context.getSessionId(), traceId, ex.getMessage());
        }
    }

    private Map<String, Object> metadata(RoutingDecision routing,
                                         GatewayResponse response,
                                         String traceId) {
        AgentContext context = routing.context();
        Map<String, Object> metadata = new LinkedHashMap<>();
        put(metadata, "intent", routing.intent() != null ? routing.intent().name() : null);
        put(metadata, "dishName", context.getDishName());
        put(metadata, "orderId", context.getOrderId());
        put(metadata, "refundReason", context.getRefundReason());
        put(metadata, "conversationState", response.getConversationState());
        metadata.put("success", response.isSuccess());
        metadata.put("contextResolved", response.isContextResolved());
        List<String> resolvedSlots = response.getResolvedSlots() != null ? response.getResolvedSlots() : List.of();
        metadata.put("resolvedSlots", resolvedSlots);
        put(metadata, "planId", routing.planId());
        put(metadata, "traceId", traceId);
        put(metadata, "sessionId", context.getSessionId());
        put(metadata, "storeId", context.getStoreId());
        return metadata;
    }

    private String boundedContent(String userInput, String responseContent) {
        String content = "user=" + safe(userInput) + "; assistant=" + safe(responseContent);
        int limit = Math.max(16, maxContentLength);
        return content.length() <= limit ? content : content.substring(0, limit);
    }

    private void put(Map<String, Object> metadata, String key, Object value) {
        if (value != null) {
            metadata.put(key, value);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
