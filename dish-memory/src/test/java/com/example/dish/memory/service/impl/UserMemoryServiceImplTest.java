package com.example.dish.memory.service.impl;

import com.example.dish.control.memory.user.model.UserMemoryDeleteRequest;
import com.example.dish.control.memory.user.model.UserProfileQuery;
import com.example.dish.control.memory.user.model.UserProfileUpsertRequest;
import com.example.dish.control.memory.user.model.UserSessionSummaryQuery;
import com.example.dish.control.memory.user.model.UserSessionSummaryUpsertRequest;
import com.example.dish.memory.storage.UserMemoryStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.Clock;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UserMemoryServiceImplTest {

    private UserMemoryServiceImpl service;
    private UserMemoryStorage storage;

    @BeforeEach
    void setUp() {
        UserMemoryStorage.clearForTest();
        Clock clock = Clock.fixed(Instant.parse("2026-08-01T00:00:00Z"), ZoneOffset.UTC);
        storage = new UserMemoryStorage(clock, Duration.ofDays(90), Duration.ofDays(30));
        service = new UserMemoryServiceImpl(storage, clock);
    }

    @Test
    void shouldIsolateProfileByTenantAndRejectStaleVersion() {
        var created = service.upsertProfile(new UserProfileUpsertRequest(
                "STORE_A", "USER_1", "SESSION_1", Map.of("spiceLevel", List.of("medium")), 0, "TRACE_1"));

        assertTrue(created.success());
        assertEquals(1, created.profile().version());
        assertEquals(List.of("medium"), service.getProfile(new UserProfileQuery("STORE_A", "USER_1", "TRACE_2"))
                .profile().preferences().get("spiceLevel"));
        assertNull(service.getProfile(new UserProfileQuery("STORE_B", "USER_1", "TRACE_3")).profile());

        var conflict = service.upsertProfile(new UserProfileUpsertRequest(
                "STORE_A", "USER_1", "SESSION_2", Map.of("spiceLevel", List.of("hot")), 0, "TRACE_4"));
        assertFalse(conflict.success());
        assertEquals("CONFLICT", conflict.status());
    }

    @Test
    void shouldRejectUnknownPreferenceAndDeleteProfileWithSummariesIdempotently() {
        var rejected = service.upsertProfile(new UserProfileUpsertRequest(
                "STORE_A", "USER_1", "SESSION_1", Map.of("phone", List.of("13800000000")), 0, "TRACE_1"));
        assertFalse(rejected.success());
        assertEquals("INVALID", rejected.status());

        service.upsertProfile(new UserProfileUpsertRequest(
                "STORE_A", "USER_1", "SESSION_1", Map.of("favoriteDishes", List.of("宫保鸡丁")), 0, "TRACE_2"));
        service.upsertSessionSummary(new UserSessionSummaryUpsertRequest(
                "STORE_A", "USER_1", "SESSION_1", "DISH_QUESTION", "COMPLETED", 1, 0, "TRACE_3"));

        assertEquals(1, service.listSessionSummaries(new UserSessionSummaryQuery("STORE_A", "USER_1", 10, "TRACE_4"))
                .summaries().size());
        assertTrue(service.deleteUserMemory(new UserMemoryDeleteRequest("STORE_A", "USER_1", "TRACE_5")).success());
        assertTrue(service.deleteUserMemory(new UserMemoryDeleteRequest("STORE_A", "USER_1", "TRACE_6")).success());
        assertNull(service.getProfile(new UserProfileQuery("STORE_A", "USER_1", "TRACE_7")).profile());
        assertTrue(service.listSessionSummaries(new UserSessionSummaryQuery("STORE_A", "USER_1", 10, "TRACE_8"))
                .summaries().isEmpty());
    }

    @Test
    void shouldBoundSummaryIndexToFiftySessions() {
        for (int index = 0; index < 51; index++) {
            service.upsertSessionSummary(new UserSessionSummaryUpsertRequest(
                    "STORE_A", "USER_1", "SESSION_" + index, "GENERAL_CHAT", "COMPLETED", 1, 0, "TRACE_" + index));
        }

        assertEquals(50, storage.summaries("STORE_A", "USER_1", 100).size());
    }
}
