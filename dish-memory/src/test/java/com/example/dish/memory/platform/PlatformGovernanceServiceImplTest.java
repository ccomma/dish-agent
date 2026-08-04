package com.example.dish.memory.platform;

import com.example.dish.control.platform.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PlatformGovernanceServiceImplTest {
    @Test
    void shouldResolveStableTenantRolloutAndRollback() {
        PlatformGovernanceServiceImpl service = new PlatformGovernanceServiceImpl(new InMemoryPlatformGovernanceStore());
        assertFalse(service.upsertRelease(release("v2", 50, "viewer", 0)).success());
        assertTrue(service.upsertRelease(release("v1", 100, "platform-admin", 0)).success());
        assertTrue(service.upsertRelease(release("v2", 50, "platform-admin", 0)).success());

        var query = new ReleaseResolveRequest("STORE_A", "dish-agent", "MEMBER_1", "SESSION_1", "TRACE_Q");
        String first = service.resolveRelease(query).selectedVersion();
        assertEquals(first, service.resolveRelease(query).selectedVersion());
        assertNull(service.resolveRelease(new ReleaseResolveRequest("STORE_B", "dish-agent", "MEMBER_1", "SESSION_1", "TRACE_B")).selectedVersion());

        assertTrue(service.upsertRelease(new AgentReleaseUpsertRequest("STORE_A", "dish-agent", "v1", "ACTIVE", 100, 1,
                "OP_1", List.of("platform-admin"), "TRACE_ROLLBACK")).success());
        assertEquals("v1", service.resolveRelease(query).selectedVersion());
    }

    @Test
    void shouldEnforceToolAllowlistAndComputeQualityReport() {
        PlatformGovernanceServiceImpl service = new PlatformGovernanceServiceImpl(new InMemoryPlatformGovernanceStore());
        assertTrue(service.upsertTool(new ToolRegistrationUpsertRequest("STORE_A", "refund.create", "workorder-team", "HIGH", "ENABLED",
                List.of("work-order"), 0, "OP_1", List.of("platform-admin"), "TRACE_T")).success());
        assertTrue(service.isToolAllowed(new ToolResolveRequest("STORE_A", "refund.create", "work-order", "TRACE_R")).allowed());
        assertFalse(service.isToolAllowed(new ToolResolveRequest("STORE_A", "refund.create", "chat", "TRACE_R")).allowed());

        var report = service.submitEvaluation(new EvaluationRunSubmitRequest("STORE_A", "RUN_1", "DATASET_V1", List.of(
                new EvaluationObservation("C1", "QUERY_ORDER", "QUERY_ORDER", true, 100, "T1"),
                new EvaluationObservation("C2", "CREATE_REFUND", "UNKNOWN", false, 300, "T2"),
                new EvaluationObservation("C3", "GENERAL_CHAT", "GENERAL_CHAT", true, 200, "T3")
        ), "OP_1", List.of("platform-admin"), "TRACE_E"));
        assertTrue(report.success());
        assertEquals(3, report.report().sampleSize());
        assertEquals(2.0 / 3.0, report.report().successRate(), 0.0001);
        assertEquals(300, report.report().p95LatencyMs());
        var missing = service.getQualityReport(new QualityReportQuery("STORE_B", "RUN_1", "TRACE_Q"));
        assertFalse(missing.success());
        assertEquals("NOT_FOUND", missing.status());
        assertNull(missing.report());
    }

    private AgentReleaseUpsertRequest release(String version, int rollout, String role, long expected) {
        return new AgentReleaseUpsertRequest("STORE_A", "dish-agent", version, "ACTIVE", rollout, expected,
                "OP_1", List.of(role), "TRACE_R");
    }
}
