package com.example.dish.memory.platform;

import com.example.dish.control.platform.model.*;
import com.example.dish.control.platform.service.PlatformGovernanceService;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;

/** 平台治理服务门面，统一发布灰度、工具授权和评测证据规则。 */
@Service
@DubboService(interfaceClass = PlatformGovernanceService.class, timeout = 5000, retries = 0)
public class PlatformGovernanceServiceImpl implements PlatformGovernanceService {
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9._:-]{1,128}");
    private static final Set<String> RELEASE_STATUS = Set.of("DRAFT", "ACTIVE", "FROZEN", "RETIRED");
    private final PlatformGovernanceStore store;
    @Autowired(required = false) private PlatformGovernanceMetrics metrics;

    public PlatformGovernanceServiceImpl(PlatformGovernanceStore store) { this.store = store; }

    public synchronized PlatformWriteResult upsertRelease(AgentReleaseUpsertRequest request) {
        if (request == null || !admin(request.operatorId(), request.operatorRoles())
                || !tokens(request.tenantId(), request.agentName(), request.version(), request.traceId())
                || !RELEASE_STATUS.contains(request.status()) || request.rolloutPercent() < 0 || request.rolloutPercent() > 100) {
            return write("release", invalid());
        }
        PlatformGovernanceStore.Release current = store.release(request.tenantId(), request.agentName(), request.version());
        long version = current == null ? 0 : current.versionNumber();
        if (version != request.expectedVersion()) return write("release", conflict(version));
        store.save(new PlatformGovernanceStore.Release(request.tenantId(), request.agentName(), request.version(),
                request.status(), request.rolloutPercent(), version + 1,
                store.nextReleaseSequence(request.tenantId(), request.agentName()), request.traceId()));
        return write("release", ok(version + 1));
    }

    public ReleaseResolveResult resolveRelease(ReleaseResolveRequest request) {
        if (request == null || !tokens(request.tenantId(), request.agentName(), request.traceId())
                || (blank(request.subjectId()) && blank(request.sessionId()))) {
            return releaseResult(new ReleaseResolveResult(false, "INVALID", null, -1));
        }
        int bucket = bucket(request.tenantId() + ":" + (blank(request.subjectId()) ? request.sessionId() : request.subjectId()) + ":" + request.agentName());
        String selected = store.releases(request.tenantId(), request.agentName()).stream()
                .filter(release -> "ACTIVE".equals(release.status()) && bucket < release.rollout())
                .sorted(Comparator.comparingLong(PlatformGovernanceStore.Release::sequence).reversed())
                .map(PlatformGovernanceStore.Release::version).findFirst().orElse(null);
        return releaseResult(new ReleaseResolveResult(true, "OK", selected, bucket));
    }

    public synchronized PlatformWriteResult upsertTool(ToolRegistrationUpsertRequest request) {
        if (request == null || !admin(request.operatorId(), request.operatorRoles())
                || !tokens(request.tenantId(), request.toolName(), request.owner(), request.traceId())
                || !Set.of("LOW", "MEDIUM", "HIGH").contains(request.riskLevel())
                || !Set.of("ENABLED", "DISABLED").contains(request.status())
                || request.allowedAgents() == null || request.allowedAgents().isEmpty() || request.allowedAgents().size() > 50
                || !request.allowedAgents().stream().allMatch(this::token)) return write("tool", invalid());
        PlatformGovernanceStore.Tool current = store.tool(request.tenantId(), request.toolName());
        long version = current == null ? 0 : current.versionNumber();
        if (version != request.expectedVersion()) return write("tool", conflict(version));
        store.save(new PlatformGovernanceStore.Tool(request.tenantId(), request.toolName(), request.owner(), request.riskLevel(),
                request.status(), List.copyOf(request.allowedAgents()), version + 1, request.traceId()));
        return write("tool", ok(version + 1));
    }

    public ToolResolveResult isToolAllowed(ToolResolveRequest request) {
        if (request == null || !tokens(request.tenantId(), request.toolName(), request.agentName(), request.traceId()))
            return toolResult(new ToolResolveResult(false, false, "INVALID"));
        PlatformGovernanceStore.Tool tool = store.tool(request.tenantId(), request.toolName());
        boolean allowed = tool != null && "ENABLED".equals(tool.status()) && tool.agents().contains(request.agentName());
        return toolResult(new ToolResolveResult(true, allowed, "OK"));
    }

    public EvaluationSubmitResult submitEvaluation(EvaluationRunSubmitRequest request) {
        if (!validEvaluation(request)) return evaluationResult("submit_evaluation", new EvaluationSubmitResult(false, "INVALID", "参数非法", null));
        List<Long> latencies = request.observations().stream().map(EvaluationObservation::latencyMs).sorted().toList();
        int sampleSize = latencies.size();
        double successRate = request.observations().stream().filter(EvaluationObservation::success).count() / (double) sampleSize;
        double accuracy = request.observations().stream().filter(item -> item.expectedIntent().equals(item.actualIntent())).count() / (double) sampleSize;
        long p95 = latencies.get(Math.max(0, (int) Math.ceil(sampleSize * 0.95) - 1));
        QualityReport report = new QualityReport(request.tenantId(), request.runId(), request.datasetVersion(), sampleSize, successRate, accuracy, p95);
        PlatformGovernanceStore.EvaluationRunFact run = new PlatformGovernanceStore.EvaluationRunFact(
                report, List.copyOf(request.observations()), request.operatorId(), request.traceId());
        if (!store.saveRunIfAbsent(request.tenantId(), request.runId(), run))
            return evaluationResult("submit_evaluation", new EvaluationSubmitResult(false, "CONFLICT", "runId 已存在", store.report(request.tenantId(), request.runId())));
        return evaluationResult("submit_evaluation", new EvaluationSubmitResult(true, "OK", "", report));
    }

    public EvaluationSubmitResult getQualityReport(QualityReportQuery query) {
        if (query == null || !tokens(query.tenantId(), query.runId(), query.traceId()))
            return evaluationResult("get_report", new EvaluationSubmitResult(false, "INVALID", "参数非法", null));
        QualityReport report = store.report(query.tenantId(), query.runId());
        if (report == null) {
            return evaluationResult("get_report",
                    new EvaluationSubmitResult(false, "NOT_FOUND", "评测报告不存在", null));
        }
        return evaluationResult("get_report", new EvaluationSubmitResult(true, "OK", "", report));
    }

    private boolean validEvaluation(EvaluationRunSubmitRequest request) {
        return request != null && admin(request.operatorId(), request.operatorRoles())
                && tokens(request.tenantId(), request.runId(), request.datasetVersion(), request.traceId())
                && request.observations() != null && !request.observations().isEmpty() && request.observations().size() <= 10000
                && request.observations().stream().noneMatch(this::invalidObservation)
                && request.observations().stream().map(EvaluationObservation::caseId).distinct().count() == request.observations().size();
    }
    private boolean invalidObservation(EvaluationObservation item) { return item == null || !tokens(item.caseId(), item.expectedIntent(), item.actualIntent(), item.traceId()) || item.latencyMs() < 0; }
    private boolean admin(String id, List<String> roles) { return token(id) && roles != null && roles.contains("platform-admin"); }
    private boolean tokens(String... values) { return Arrays.stream(values).allMatch(this::token); }
    private boolean token(String value) { return value != null && TOKEN.matcher(value).matches(); }
    private boolean blank(String value) { return value == null || value.isBlank(); }
    private PlatformWriteResult invalid() { return new PlatformWriteResult(false, "INVALID", "参数非法", 0); }
    private PlatformWriteResult conflict(long version) { return new PlatformWriteResult(false, "CONFLICT", "版本冲突", version); }
    private PlatformWriteResult ok(long version) { return new PlatformWriteResult(true, "OK", "", version); }
    private PlatformWriteResult write(String op, PlatformWriteResult result) { record(op, result.status()); return result; }
    private ReleaseResolveResult releaseResult(ReleaseResolveResult result) { record("resolve_release", result.status()); return result; }
    private ToolResolveResult toolResult(ToolResolveResult result) { record("resolve_tool", result.status()); return result; }
    private EvaluationSubmitResult evaluationResult(String op, EvaluationSubmitResult result) { record(op, result.status()); return result; }
    private void record(String operation, String outcome) { if (metrics != null) metrics.record(operation, outcome.toLowerCase()); }
    private int bucket(String key) { try { byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8)); return Math.floorMod(((hash[0] & 255) << 8) | (hash[1] & 255), 100); } catch (Exception ex) { throw new IllegalStateException(ex); } }
}
