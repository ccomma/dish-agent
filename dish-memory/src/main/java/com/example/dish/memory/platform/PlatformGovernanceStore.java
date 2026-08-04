package com.example.dish.memory.platform;

import com.example.dish.control.platform.model.EvaluationObservation;
import com.example.dish.control.platform.model.QualityReport;

import java.io.Serializable;
import java.util.List;

/** 平台治理事实存储端口，隔离内存与 Redis 实现。 */
public interface PlatformGovernanceStore {

    record Release(String tenant, String agent, String version, String status, int rollout,
                   long versionNumber, long sequence, String traceId) implements Serializable { }

    record Tool(String tenant, String name, String owner, String risk, String status,
                List<String> agents, long versionNumber, String traceId) implements Serializable { }

    record EvaluationRunFact(QualityReport report, List<EvaluationObservation> observations,
                             String operatorId, String sourceTraceId) implements Serializable { }

    Release release(String tenant, String agent, String version);

    List<Release> releases(String tenant, String agent);

    void save(Release release);

    Tool tool(String tenant, String name);

    void save(Tool tool);

    boolean saveRunIfAbsent(String tenant, String runId, EvaluationRunFact run);

    QualityReport report(String tenant, String runId);

    long nextReleaseSequence(String tenant, String agent);
}
