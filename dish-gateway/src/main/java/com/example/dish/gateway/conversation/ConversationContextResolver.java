package com.example.dish.gateway.conversation;

import com.example.dish.common.context.AgentContext;
import com.example.dish.common.classifier.IntentType;
import com.example.dish.common.contract.RoutingDecision;
import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryTimelineEntry;
import com.example.dish.control.memory.model.MemoryTimelineRequest;
import com.example.dish.control.memory.model.MemoryTimelineResult;
import com.example.dish.control.memory.service.MemoryTimelineService;
import org.apache.dubbo.config.annotation.DubboReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 会话上下文解析器。
 * 只从同租户、同 session 的短期对话轮次补齐本轮缺失槽位。
 */
@Component
public class ConversationContextResolver {

    private static final Logger log = LoggerFactory.getLogger(ConversationContextResolver.class);
    private static final String DIALOGUE_TURN = "dialogue_turn";

    @DubboReference(timeout = 5000, retries = 0, check = false)
    private MemoryTimelineService memoryTimelineService;

    @Value("${conversation.context.max-turns:12}")
    private int maxTurns = 12;

    public ConversationContextResolver() {
    }

    ConversationContextResolver(MemoryTimelineService memoryTimelineService) {
        this.memoryTimelineService = memoryTimelineService;
    }

    public ConversationContextResolution resolve(RoutingDecision routing, String traceId) {
        if (!hasConversationBoundary(routing)) {
            return new ConversationContextResolution(routing, ContextResolutionOutcome.EMPTY, List.of());
        }

        AgentContext current = routing.context();
        try {
            MemoryTimelineResult timeline = memoryTimelineService.timeline(new MemoryTimelineRequest(
                    current.getStoreId(),
                    current.getSessionId(),
                    DIALOGUE_TURN,
                    MemoryLayer.SHORT_TERM_SESSION,
                    null,
                    Map.of(),
                    Math.max(1, maxTurns),
                    traceId
            ));
            List<MemoryTimelineEntry> entries = timeline != null && timeline.entries() != null
                    ? timeline.entries() : List.of();
            return mergeMissingSlots(routing, entries);
        } catch (Exception ex) {
            log.warn("conversation context unavailable: sessionId={}, traceId={}, message={}",
                    current.getSessionId(), traceId, ex.getMessage());
            return new ConversationContextResolution(routing, ContextResolutionOutcome.UNAVAILABLE, List.of());
        }
    }

    private ConversationContextResolution mergeMissingSlots(RoutingDecision routing,
                                                             List<MemoryTimelineEntry> entries) {
        AgentContext current = routing.context();
        String dishName = current.getDishName();
        String orderId = current.getOrderId();
        String refundReason = current.getRefundReason();
        List<String> resolvedSlots = new ArrayList<>();

        IntentType intent = routing.intent();
        if (supportsDishContext(intent) && isBlank(dishName)) {
            dishName = latest(entries, "dishName");
            addIfResolved(resolvedSlots, "dishName", dishName);
        }
        if (supportsOrderContext(intent) && isBlank(orderId)) {
            orderId = latest(entries, "orderId");
            addIfResolved(resolvedSlots, "orderId", orderId);
        }
        if (intent == IntentType.CREATE_REFUND && isBlank(refundReason)) {
            refundReason = latest(entries, "refundReason");
            addIfResolved(resolvedSlots, "refundReason", refundReason);
        }

        if (resolvedSlots.isEmpty()) {
            return new ConversationContextResolution(routing, ContextResolutionOutcome.EMPTY, List.of());
        }

        AgentContext resolvedContext = current.copyBuilder()
                .dishName(dishName)
                .orderId(orderId)
                .refundReason(refundReason)
                .build();
        Map<String, Object> metadata = new LinkedHashMap<>(routing.metadata());
        metadata.put("contextResolved", true);
        metadata.put("resolvedSlots", List.copyOf(resolvedSlots));
        metadata.put("contextSource", DIALOGUE_TURN);

        RoutingDecision resolvedRouting = RoutingDecision.builder()
                .intent(routing.intent())
                .targetAgent(routing.targetAgent())
                .reason(routing.reason())
                .context(resolvedContext)
                .planId(routing.planId())
                .executionSteps(routing.executionSteps())
                .executionMode(routing.executionMode())
                .confidence(routing.confidence())
                .metadata(metadata)
                .build();
        return new ConversationContextResolution(
                resolvedRouting,
                ContextResolutionOutcome.RESOLVED,
                List.copyOf(resolvedSlots)
        );
    }

    private String latest(List<MemoryTimelineEntry> entries, String key) {
        for (MemoryTimelineEntry entry : entries) {
            if (entry == null || entry.metadata() == null) {
                continue;
            }
            Object value = entry.metadata().get(key);
            if (value instanceof String text && !text.isBlank()) {
                return text;
            }
        }
        return null;
    }

    private void addIfResolved(List<String> slots, String slot, String value) {
        if (!isBlank(value)) {
            slots.add(slot);
        }
    }

    private boolean supportsDishContext(IntentType intent) {
        return intent == IntentType.QUERY_INVENTORY
                || intent == IntentType.DISH_QUESTION
                || intent == IntentType.DISH_INGREDIENT
                || intent == IntentType.DISH_COOKING_METHOD;
    }

    private boolean supportsOrderContext(IntentType intent) {
        return intent == IntentType.QUERY_ORDER || intent == IntentType.CREATE_REFUND;
    }

    private boolean hasConversationBoundary(RoutingDecision routing) {
        return routing != null
                && routing.context() != null
                && !isBlank(routing.context().getStoreId())
                && !isBlank(routing.context().getSessionId());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
