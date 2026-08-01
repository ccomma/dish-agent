package com.example.dish.gateway.memory;

import com.example.dish.common.classifier.IntentType;
import com.example.dish.common.context.AgentContext;
import com.example.dish.common.contract.RoutingDecision;
import com.example.dish.control.memory.user.model.*;
import com.example.dish.control.memory.user.service.UserMemoryService;
import com.example.dish.gateway.dto.GatewayResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UserMemoryGatewayTest {
    @Test
    void shouldInjectProfileAndSkipInvalidOrMissingSubject() {
        FakeService service = new FakeService();
        UserMemoryGateway gateway = new UserMemoryGateway(service);
        RoutingDecision routing = routing();

        RoutingDecision enriched = gateway.enrich(routing, "MEMBER_1", "TRACE_1");

        assertEquals("MEMBER_1", enriched.context().getSubjectId());
        assertEquals(List.of("medium"), enriched.context().getUserPreferences().get("spiceLevel"));
        assertEquals(1, service.reads);
        assertSame(routing, gateway.enrich(routing, null, "TRACE_2"));
        assertThrows(IllegalArgumentException.class, () -> gateway.enrich(routing, "bad subject", "TRACE_3"));
    }

    @Test
    void shouldNotFailConversationWhenSummaryWriteFails() {
        FakeService service = new FakeService();
        service.failSummary = true;
        UserMemoryGateway gateway = new UserMemoryGateway(service);
        RoutingDecision routing = routingWithSubject();
        GatewayResponse response = new GatewayResponse();
        response.setSuccess(true);
        response.setConversationState("COMPLETED");

        assertDoesNotThrow(() -> gateway.recordSummary(routing, response, "TRACE_1"));
    }

    private RoutingDecision routing() {
        return RoutingDecision.builder().intent(IntentType.GENERAL_CHAT).targetAgent(RoutingDecision.TARGET_CHAT)
                .context(AgentContext.builder().storeId("STORE_1").sessionId("SESSION_1").build()).build();
    }
    private RoutingDecision routingWithSubject() {
        RoutingDecision routing = routing();
        return RoutingDecision.builder().intent(routing.intent()).targetAgent(routing.targetAgent())
                .context(routing.context().copyBuilder().subjectId("MEMBER_1").build()).build();
    }

    private static class FakeService implements UserMemoryService {
        int reads;
        boolean failSummary;
        public UserProfileResult getProfile(UserProfileQuery query) { reads++; return new UserProfileResult(true, "OK", "", new UserProfile(query.tenantId(), query.subjectId(), Map.of("spiceLevel", List.of("medium")), 1, "S", "T", null, null)); }
        public UserProfileResult upsertProfile(UserProfileUpsertRequest request) { throw new UnsupportedOperationException(); }
        public UserSessionSummaryResult listSessionSummaries(UserSessionSummaryQuery query) { throw new UnsupportedOperationException(); }
        public UserSessionSummaryResult upsertSessionSummary(UserSessionSummaryUpsertRequest request) { if (failSummary) throw new IllegalStateException("down"); return new UserSessionSummaryResult(true, "OK", "", null, List.of()); }
        public UserMemoryDeleteResult deleteUserMemory(UserMemoryDeleteRequest request) { throw new UnsupportedOperationException(); }
    }
}
