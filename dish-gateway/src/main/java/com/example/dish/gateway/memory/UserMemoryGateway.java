package com.example.dish.gateway.memory;

import com.example.dish.common.contract.RoutingDecision;
import com.example.dish.control.memory.user.model.*;
import com.example.dish.control.memory.user.service.UserMemoryService;
import com.example.dish.gateway.dto.GatewayResponse;
import org.apache.dubbo.config.annotation.DubboReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Gateway 用户记忆边界，负责安全装配和非阻断摘要写入。 */
@Component
public class UserMemoryGateway {
    private static final Logger log = LoggerFactory.getLogger(UserMemoryGateway.class);

    @DubboReference(timeout = 5000, retries = 0, check = false)
    private UserMemoryService service;

    public UserMemoryGateway() { }
    UserMemoryGateway(UserMemoryService service) { this.service = service; }

    public RoutingDecision enrich(RoutingDecision routing, String subjectId, String traceId) {
        if (subjectId == null || subjectId.isBlank()) return routing;
        if (!SubjectIdentitySupport.isValid(subjectId)) throw new IllegalArgumentException("X-Subject-Id 格式非法");
        Map<String, List<String>> preferences = Map.of();
        try {
            UserProfileResult result = service.getProfile(new UserProfileQuery(routing.context().getStoreId(), subjectId, traceId));
            if (result != null && result.success() && result.profile() != null) preferences = result.profile().preferences();
        } catch (Exception ex) {
            log.warn("user profile unavailable: sessionId={}, traceId={}", routing.context().getSessionId(), traceId);
        }
        return copy(routing, routing.context().copyBuilder().subjectId(subjectId).userPreferences(preferences).build());
    }

    public void recordSummary(RoutingDecision routing, GatewayResponse response, String traceId) {
        if (routing == null || routing.context() == null || routing.context().getSubjectId() == null || response == null || !response.isSuccess()) return;
        try {
            long version = service.listSessionSummaries(new UserSessionSummaryQuery(
                    routing.context().getStoreId(), routing.context().getSubjectId(), 50, traceId)).summaries().stream()
                    .filter(item -> routing.context().getSessionId().equals(item.sessionId())).mapToLong(UserSessionSummary::version).findFirst().orElse(0);
            service.upsertSessionSummary(new UserSessionSummaryUpsertRequest(
                    routing.context().getStoreId(), routing.context().getSubjectId(), routing.context().getSessionId(),
                    routing.intent() == null ? "UNKNOWN" : routing.intent().name(), response.getConversationState(),
                    Math.toIntExact(version + 1), version, traceId));
        } catch (Exception ex) {
            log.warn("user session summary unavailable: sessionId={}, traceId={}", routing.context().getSessionId(), traceId);
        }
    }

    private RoutingDecision copy(RoutingDecision source, com.example.dish.common.context.AgentContext context) {
        return RoutingDecision.builder().intent(source.intent()).targetAgent(source.targetAgent()).reason(source.reason())
                .context(context).planId(source.planId()).executionSteps(source.executionSteps())
                .executionMode(source.executionMode()).confidence(source.confidence()).metadata(source.metadata()).build();
    }
}
