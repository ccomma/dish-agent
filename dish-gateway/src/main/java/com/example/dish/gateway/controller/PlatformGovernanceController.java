package com.example.dish.gateway.controller;

import com.example.dish.control.platform.model.*;
import com.example.dish.control.platform.service.PlatformGovernanceService;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static com.example.dish.gateway.config.TraceIdFilter.TRACE_HEADER;

/** 平台治理 HTTP 门面，写操作统一装配可信 operator header。 */
@RestController
@RequestMapping("/api/platform")
public class PlatformGovernanceController {
    @DubboReference(timeout = 5000, retries = 0, check = false)
    private PlatformGovernanceService service;

    @PutMapping("/releases")
    public PlatformWriteResult release(@RequestBody ReleaseBody body, HttpServletRequest http) {
        if (body == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请求体不能为空");
        Operator operator = operator(http);
        return service.upsertRelease(new AgentReleaseUpsertRequest(store(http), body.agentName(), body.version(), body.status(),
                body.rolloutPercent(), body.expectedVersion(), operator.id(), operator.roles(), trace(http)));
    }

    @GetMapping("/releases/resolve")
    public ReleaseResolveResult resolve(@RequestParam String agentName, @RequestParam(required=false) String subjectId,
                                        @RequestParam(required=false) String sessionId, HttpServletRequest http) {
        return service.resolveRelease(new ReleaseResolveRequest(store(http), agentName, subjectId, sessionId, trace(http)));
    }

    @PutMapping("/tools")
    public PlatformWriteResult tool(@RequestBody ToolBody body, HttpServletRequest http) {
        if (body == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请求体不能为空");
        Operator operator = operator(http);
        return service.upsertTool(new ToolRegistrationUpsertRequest(store(http), body.toolName(), body.owner(), body.riskLevel(),
                body.status(), body.allowedAgents(), body.expectedVersion(), operator.id(), operator.roles(), trace(http)));
    }

    @PostMapping("/evaluations")
    public EvaluationSubmitResult evaluation(@RequestBody EvaluationBody body, HttpServletRequest http) {
        if (body == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请求体不能为空");
        Operator operator = operator(http);
        return service.submitEvaluation(new EvaluationRunSubmitRequest(store(http), body.runId(), body.datasetVersion(),
                body.observations(), operator.id(), operator.roles(), trace(http)));
    }

    @GetMapping("/tools/resolve")
    public ToolResolveResult resolveTool(@RequestParam String toolName, @RequestParam String agentName, HttpServletRequest http) {
        return service.isToolAllowed(new ToolResolveRequest(store(http), toolName, agentName, trace(http)));
    }

    @GetMapping("/evaluations/{runId}")
    public EvaluationSubmitResult report(@PathVariable String runId, HttpServletRequest http) {
        return service.getQualityReport(new QualityReportQuery(store(http), runId, trace(http)));
    }

    private Operator operator(HttpServletRequest http) {
        String id = http.getHeader("X-Operator-Id");
        String roles = http.getHeader("X-Operator-Roles");
        if (id == null || id.isBlank() || roles == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "缺少控制面身份");
        List<String> parsed = Arrays.stream(roles.split(",")).map(String::trim).filter(v -> !v.isBlank()).toList();
        if (!parsed.contains("platform-admin")) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "缺少 platform-admin 角色");
        return new Operator(id, parsed);
    }
    private String store(HttpServletRequest http) { String value=http.getHeader("X-Store-Id"); if(value==null||value.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"X-Store-Id 非法"); return value; }
    private String trace(HttpServletRequest http) { String value=http.getHeader(TRACE_HEADER); return value==null||value.isBlank()?"TRC-GW-"+UUID.randomUUID().toString().substring(0,8):value; }

    public record ReleaseBody(String agentName,String version,String status,int rolloutPercent,long expectedVersion) { }
    public record ToolBody(String toolName,String owner,String riskLevel,String status,List<String> allowedAgents,long expectedVersion) { }
    public record EvaluationBody(String runId,String datasetVersion,List<EvaluationObservation> observations) { }
    private record Operator(String id,List<String> roles) { }
}
