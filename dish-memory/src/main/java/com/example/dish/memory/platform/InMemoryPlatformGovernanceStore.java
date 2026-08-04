package com.example.dish.memory.platform;

import com.example.dish.control.platform.model.QualityReport;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** 单实例平台治理事实存储，用于本地运行和确定性测试。 */
public class InMemoryPlatformGovernanceStore implements PlatformGovernanceStore {
    private final Map<String, Release> releases = new ConcurrentHashMap<>();
    private final Map<String, Tool> tools = new ConcurrentHashMap<>();
    private final Map<String, EvaluationRunFact> runs = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> sequences = new ConcurrentHashMap<>();

    @Override
    public Release release(String tenant, String agent, String version) {
        return releases.get(releaseKey(tenant, agent, version));
    }

    @Override
    public List<Release> releases(String tenant, String agent) {
        return releases.values().stream()
                .filter(release -> release.tenant().equals(tenant) && release.agent().equals(agent))
                .toList();
    }

    @Override
    public void save(Release release) {
        releases.put(releaseKey(release.tenant(), release.agent(), release.version()), release);
    }

    @Override
    public Tool tool(String tenant, String name) {
        return tools.get(toolKey(tenant, name));
    }

    @Override
    public void save(Tool tool) {
        tools.put(toolKey(tool.tenant(), tool.name()), tool);
    }

    @Override
    public boolean saveRunIfAbsent(String tenant, String runId, EvaluationRunFact run) {
        return runs.putIfAbsent(runKey(tenant, runId), run) == null;
    }

    @Override
    public QualityReport report(String tenant, String runId) {
        EvaluationRunFact run = runs.get(runKey(tenant, runId));
        return run == null ? null : run.report();
    }

    @Override
    public long nextReleaseSequence(String tenant, String agent) {
        return sequences.computeIfAbsent(sequenceKey(tenant, agent), ignored -> new AtomicLong()).incrementAndGet();
    }

    private String releaseKey(String tenant, String agent, String version) {
        return tenant + "::" + agent + "::" + version;
    }

    private String toolKey(String tenant, String name) {
        return tenant + "::" + name;
    }

    private String runKey(String tenant, String runId) {
        return tenant + "::" + runId;
    }

    private String sequenceKey(String tenant, String agent) {
        return tenant + "::" + agent;
    }
}
