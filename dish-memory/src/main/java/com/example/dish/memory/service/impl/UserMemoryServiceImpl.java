package com.example.dish.memory.service.impl;

import com.example.dish.control.memory.user.model.*;
import com.example.dish.control.memory.user.service.UserMemoryService;
import com.example.dish.memory.storage.UserMemoryStorage;
import com.example.dish.memory.observability.UserMemoryMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.LinkedHashMap;
import java.util.Collections;

/** 用户级记忆服务门面，负责身份边界、偏好白名单、版本与删除语义。 */
@Service
@DubboService(interfaceClass = UserMemoryService.class, timeout = 5000, retries = 0)
public class UserMemoryServiceImpl implements UserMemoryService {
    private static final Set<String> ALLOWED = Set.of("spiceLevel", "dietaryRestrictions", "favoriteDishes");
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9._:-]{1,128}");
    private final UserMemoryStorage storage;
    private final Clock clock;
    @Autowired(required = false)
    private UserMemoryMetrics metrics;

    public UserMemoryServiceImpl(UserMemoryStorage storage) { this(storage, Clock.systemUTC()); }
    UserMemoryServiceImpl(UserMemoryStorage storage, Clock clock) { this.storage = storage; this.clock = clock; }

    @Override
    public UserProfileResult getProfile(UserProfileQuery query) {
        if (query == null || !validIdentity(query.tenantId(), query.subjectId())) return profileResult("get_profile", invalidProfile());
        return profileResult("get_profile", new UserProfileResult(true, "OK", "", storage.profile(query.tenantId(), query.subjectId())));
    }

    @Override
    public synchronized UserProfileResult upsertProfile(UserProfileUpsertRequest request) {
        if (request == null || !validIdentity(request.tenantId(), request.subjectId()) || !validPreferences(request.preferences())) return profileResult("upsert_profile", invalidProfile());
        UserProfile current = storage.profile(request.tenantId(), request.subjectId());
        long currentVersion = current == null ? 0 : current.version();
        if (request.expectedVersion() != currentVersion) return profileResult("upsert_profile", new UserProfileResult(false, "CONFLICT", "版本冲突", current));
        var now = clock.instant();
        var profile = new UserProfile(request.tenantId(), request.subjectId(), immutablePreferences(request.preferences()),
                currentVersion + 1, request.sessionId(), request.traceId(), now, now.plus(storage.profileTtl()));
        storage.saveProfile(profile);
        return profileResult("upsert_profile", new UserProfileResult(true, "OK", "", profile));
    }

    @Override
    public UserSessionSummaryResult listSessionSummaries(UserSessionSummaryQuery query) {
        if (query == null || !validIdentity(query.tenantId(), query.subjectId()) || query.limit() < 1 || query.limit() > 50)
            return summaryResult("list_summary", new UserSessionSummaryResult(false, "INVALID", "参数非法", null, List.of()));
        return summaryResult("list_summary", new UserSessionSummaryResult(true, "OK", "", null, storage.summaries(query.tenantId(), query.subjectId(), query.limit())));
    }

    @Override
    public synchronized UserSessionSummaryResult upsertSessionSummary(UserSessionSummaryUpsertRequest request) {
        if (request == null || !validIdentity(request.tenantId(), request.subjectId()) || !validToken(request.sessionId(), 128)
                || !validToken(request.lastIntent(), 64) || !validToken(request.conversationState(), 64) || request.turnCount() < 1)
            return summaryResult("upsert_summary", new UserSessionSummaryResult(false, "INVALID", "参数非法", null, List.of()));
        UserSessionSummary current = storage.summary(request.tenantId(), request.subjectId(), request.sessionId());
        long version = current == null ? 0 : current.version();
        if (request.expectedVersion() != version)
            return summaryResult("upsert_summary", new UserSessionSummaryResult(false, "CONFLICT", "版本冲突", current, List.of()));
        var now = clock.instant();
        var summary = new UserSessionSummary(request.tenantId(), request.subjectId(), request.sessionId(),
                request.lastIntent(), request.conversationState(), request.turnCount(), version + 1,
                request.traceId(), now, now.plus(storage.summaryTtl()));
        storage.saveSummary(summary);
        return summaryResult("upsert_summary", new UserSessionSummaryResult(true, "OK", "", summary, List.of(summary)));
    }

    @Override
    public UserMemoryDeleteResult deleteUserMemory(UserMemoryDeleteRequest request) {
        if (request == null || !validIdentity(request.tenantId(), request.subjectId())) return deleteResult(new UserMemoryDeleteResult(false, "INVALID", "参数非法"));
        storage.delete(request.tenantId(), request.subjectId());
        return deleteResult(new UserMemoryDeleteResult(true, "OK", ""));
    }

    private boolean validPreferences(Map<String, List<String>> preferences) {
        if (preferences == null || preferences.isEmpty() || preferences.size() > ALLOWED.size() || !ALLOWED.containsAll(preferences.keySet())) return false;
        return preferences.values().stream().allMatch(values -> values != null && !values.isEmpty() && values.size() <= 20
                && values.stream().allMatch(value -> value != null && !value.isBlank() && value.length() <= 100));
    }
    private boolean validIdentity(String tenantId, String subjectId) { return validToken(tenantId, 128) && subjectId != null && ID.matcher(subjectId).matches(); }
    private boolean validToken(String value, int max) { return value != null && !value.isBlank() && value.length() <= max; }
    private UserProfileResult invalidProfile() { return new UserProfileResult(false, "INVALID", "参数非法", null); }
    private UserProfileResult profileResult(String operation, UserProfileResult result) { record(operation, result.status()); return result; }
    private UserSessionSummaryResult summaryResult(String operation, UserSessionSummaryResult result) { record(operation, result.status()); return result; }
    private UserMemoryDeleteResult deleteResult(UserMemoryDeleteResult result) { record("delete", result.status()); return result; }
    private void record(String operation, String outcome) { if (metrics != null) metrics.record(operation, outcome.toLowerCase()); }
    private Map<String, List<String>> immutablePreferences(Map<String, List<String>> preferences) {
        Map<String, List<String>> copied = new LinkedHashMap<>();
        preferences.forEach((key, values) -> copied.put(key, List.copyOf(values)));
        return Collections.unmodifiableMap(copied);
    }
}
