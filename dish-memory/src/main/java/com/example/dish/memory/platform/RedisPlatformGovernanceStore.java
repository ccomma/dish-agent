package com.example.dish.memory.platform;

import com.example.dish.control.platform.model.QualityReport;
import com.example.dish.memory.support.VersionedRedisValueCodec;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

/** 平台治理 Redis 适配器，使用 tenant 前缀隔离 release、tool 和 evaluation。 */
public class RedisPlatformGovernanceStore implements PlatformGovernanceStore {
    private final StringRedisTemplate redis;

    public RedisPlatformGovernanceStore(StringRedisTemplate redis) { this.redis = redis; }

    public Release release(String tenant, String agent, String version) {
        return VersionedRedisValueCodec.decode(redis.opsForValue().get(releaseKey(tenant, agent, version)), Release.class);
    }
    public List<Release> releases(String tenant, String agent) {
        var versions = redis.opsForSet().members(releaseIndexKey(tenant, agent));
        if (versions == null) return List.of();
        return versions.stream().map(version -> release(tenant, agent, version)).filter(java.util.Objects::nonNull).toList();
    }
    public void save(Release release) {
        redis.opsForValue().set(releaseKey(release.tenant(), release.agent(), release.version()), VersionedRedisValueCodec.encode(release));
        redis.opsForSet().add(releaseIndexKey(release.tenant(), release.agent()), release.version());
    }
    public Tool tool(String tenant, String name) {
        return VersionedRedisValueCodec.decode(redis.opsForValue().get(toolKey(tenant, name)), Tool.class);
    }
    public void save(Tool tool) {
        redis.opsForValue().set(toolKey(tool.tenant(), tool.name()), VersionedRedisValueCodec.encode(tool));
    }
    public boolean saveRunIfAbsent(String tenant, String runId, EvaluationRunFact run) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(runKey(tenant, runId), VersionedRedisValueCodec.encode(run)));
    }
    public QualityReport report(String tenant, String runId) {
        EvaluationRunFact run = VersionedRedisValueCodec.decode(
                redis.opsForValue().get(runKey(tenant, runId)), EvaluationRunFact.class);
        return run == null ? null : run.report();
    }
    public long nextReleaseSequence(String tenant, String agent) {
        Long value = redis.opsForValue().increment(sequenceKey(tenant, agent));
        return value == null ? 0 : value;
    }

    private String releaseKey(String tenant, String agent, String version) {
        return "dish:platform:" + tenant + ":release:" + agent + ":" + version;
    }
    private String releaseIndexKey(String tenant, String agent) {
        return "dish:platform:" + tenant + ":release:" + agent + ":versions";
    }
    private String sequenceKey(String tenant, String agent) {
        return "dish:platform:" + tenant + ":release:" + agent + ":sequence";
    }
    private String toolKey(String tenant, String name) {
        return "dish:platform:" + tenant + ":tool:" + name;
    }
    private String runKey(String tenant, String runId) {
        return "dish:platform:" + tenant + ":evaluation:" + runId;
    }
}
