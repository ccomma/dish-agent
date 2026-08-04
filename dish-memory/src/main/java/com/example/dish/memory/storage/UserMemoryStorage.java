package com.example.dish.memory.storage;

import com.example.dish.control.memory.user.model.UserProfile;
import com.example.dish.control.memory.user.model.UserSessionSummary;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.example.dish.memory.support.VersionedRedisValueCodec;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 用户记忆存储适配器，统一维护 tenant + subject 隔离和过期清理。 */
@Component
public class UserMemoryStorage {
    private static final int MAX_SUMMARIES_PER_SUBJECT = 50;
    private static final Map<String, UserProfile> PROFILES = new ConcurrentHashMap<>();
    private static final Map<String, UserSessionSummary> SUMMARIES = new ConcurrentHashMap<>();

    private final Clock clock;
    @Value("${memory.user-profile.ttl:90d}")
    private Duration profileTtl;
    @Value("${memory.user-summary.ttl:30d}")
    private Duration summaryTtl;
    @Value("${memory.mode:bootstrap}")
    private String memoryMode = "bootstrap";
    @Autowired(required = false)
    private StringRedisTemplate redisTemplate;

    public UserMemoryStorage() {
        this(Clock.systemUTC(), Duration.ofDays(90), Duration.ofDays(30));
    }

    public UserMemoryStorage(Clock clock, Duration profileTtl, Duration summaryTtl) {
        this.clock = clock;
        this.profileTtl = profileTtl;
        this.summaryTtl = summaryTtl;
    }

    public UserProfile profile(String tenantId, String subjectId) {
        if (usesRedis()) return VersionedRedisValueCodec.decode(redisTemplate.opsForValue().get(profileKey(tenantId, subjectId)), UserProfile.class);
        UserProfile profile = PROFILES.get(subjectKey(tenantId, subjectId));
        if (profile != null && !profile.expiresAt().isAfter(clock.instant())) {
            PROFILES.remove(subjectKey(tenantId, subjectId));
            return null;
        }
        return profile;
    }

    public void saveProfile(UserProfile profile) {
        if (usesRedis()) {
            redisTemplate.opsForValue().set(profileKey(profile.tenantId(), profile.subjectId()), VersionedRedisValueCodec.encode(profile), profileTtl);
            return;
        }
        PROFILES.put(subjectKey(profile.tenantId(), profile.subjectId()), profile);
    }
    public Duration profileTtl() { return profileTtl; }
    public Duration summaryTtl() { return summaryTtl; }

    public UserSessionSummary summary(String tenantId, String subjectId, String sessionId) {
        if (usesRedis()) return VersionedRedisValueCodec.decode(redisTemplate.opsForValue().get(summaryRedisKey(tenantId, subjectId, sessionId)), UserSessionSummary.class);
        String key = summaryKey(tenantId, subjectId, sessionId);
        UserSessionSummary summary = SUMMARIES.get(key);
        if (summary != null && !summary.expiresAt().isAfter(clock.instant())) {
            SUMMARIES.remove(key);
            return null;
        }
        return summary;
    }

    public void saveSummary(UserSessionSummary summary) {
        if (usesRedis()) {
            String key = summaryRedisKey(summary.tenantId(), summary.subjectId(), summary.sessionId());
            redisTemplate.opsForValue().set(key, VersionedRedisValueCodec.encode(summary), summaryTtl);
            String index = summaryIndexKey(summary.tenantId(), summary.subjectId());
            redisTemplate.opsForSet().add(index, summary.sessionId());
            redisTemplate.expire(index, summaryTtl);
            pruneRedisSummaries(summary.tenantId(), summary.subjectId(), index);
            return;
        }
        SUMMARIES.put(summaryKey(summary.tenantId(), summary.subjectId(), summary.sessionId()), summary);
        pruneInMemorySummaries(summary.tenantId(), summary.subjectId());
    }

    public List<UserSessionSummary> summaries(String tenantId, String subjectId, int limit) {
        if (usesRedis()) {
            var members = redisTemplate.opsForSet().members(summaryIndexKey(tenantId, subjectId));
            if (members == null) return List.of();
            return members.stream().map(sessionId -> summary(tenantId, subjectId, sessionId)).filter(java.util.Objects::nonNull)
                    .sorted(Comparator.comparing(UserSessionSummary::updatedAt).reversed()).limit(Math.max(0, limit)).toList();
        }
        String prefix = subjectKey(tenantId, subjectId) + "::";
        SUMMARIES.entrySet().removeIf(entry -> entry.getKey().startsWith(prefix)
                && !entry.getValue().expiresAt().isAfter(clock.instant()));
        return SUMMARIES.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(prefix))
                .map(Map.Entry::getValue)
                .sorted(Comparator.comparing(UserSessionSummary::updatedAt).reversed())
                .limit(Math.max(0, limit))
                .toList();
    }

    public void delete(String tenantId, String subjectId) {
        if (usesRedis()) {
            String index = summaryIndexKey(tenantId, subjectId);
            var members = redisTemplate.opsForSet().members(index);
            if (members != null) members.forEach(sessionId -> redisTemplate.delete(summaryRedisKey(tenantId, subjectId, sessionId)));
            redisTemplate.delete(List.of(profileKey(tenantId, subjectId), index));
            return;
        }
        String subjectKey = subjectKey(tenantId, subjectId);
        PROFILES.remove(subjectKey);
        new ArrayList<>(SUMMARIES.keySet()).stream()
                .filter(key -> key.startsWith(subjectKey + "::"))
                .forEach(SUMMARIES::remove);
    }

    public static void clearForTest() { PROFILES.clear(); SUMMARIES.clear(); }
    private static String subjectKey(String tenantId, String subjectId) { return tenantId + "::" + subjectId; }
    private static String summaryKey(String tenantId, String subjectId, String sessionId) { return subjectKey(tenantId, subjectId) + "::" + sessionId; }
    private boolean usesRedis() { return "redis".equalsIgnoreCase(memoryMode) && redisTemplate != null; }
    private static String profileKey(String tenantId, String subjectId) { return "dish:memory:" + tenantId + ":subject:" + subjectId + ":profile"; }
    private static String summaryRedisKey(String tenantId, String subjectId, String sessionId) { return "dish:memory:" + tenantId + ":subject:" + subjectId + ":summary:" + sessionId; }
    private static String summaryIndexKey(String tenantId, String subjectId) { return "dish:memory:" + tenantId + ":subject:" + subjectId + ":summaries"; }
    private void pruneInMemorySummaries(String tenantId, String subjectId) {
        List<UserSessionSummary> current = summaries(tenantId, subjectId, Integer.MAX_VALUE);
        current.stream().skip(MAX_SUMMARIES_PER_SUBJECT)
                .forEach(item -> SUMMARIES.remove(summaryKey(tenantId, subjectId, item.sessionId())));
    }
    private void pruneRedisSummaries(String tenantId, String subjectId, String index) {
        var members = redisTemplate.opsForSet().members(index);
        if (members == null || members.size() <= MAX_SUMMARIES_PER_SUBJECT) return;
        members.stream().map(sessionId -> summary(tenantId, subjectId, sessionId)).filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparing(UserSessionSummary::updatedAt).reversed())
                .skip(MAX_SUMMARIES_PER_SUBJECT).forEach(item -> {
                    redisTemplate.delete(summaryRedisKey(tenantId, subjectId, item.sessionId()));
                    redisTemplate.opsForSet().remove(index, item.sessionId());
                });
    }
}
