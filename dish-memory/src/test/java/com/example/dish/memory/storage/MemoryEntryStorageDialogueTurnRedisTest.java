package com.example.dish.memory.storage;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryTimelineRequest;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.ZSetOperations;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryEntryStorageDialogueTurnRedisTest {

    @Test
    void shouldStoreDialogueTurnInDedicatedTimelineWithTtl() throws Exception {
        RecordingRedisTemplate redis = new RecordingRedisTemplate();
        MemoryEntryStorage storage = redisStorage(redis);

        storage.append("STORE-1", "SESSION-1", MemoryLayer.SHORT_TERM_SESSION,
                "dialogue_turn", "turn", Map.of(), "trace-1");

        String expectedKey = "dish:memory:STORE-1:session:SESSION-1:dialogue-turns";
        assertEquals(List.of(expectedKey), redis.zsetKeys);
        assertEquals(expectedKey, redis.expiredKey);
        assertEquals(Duration.ofHours(12), redis.expiry);
    }

    @Test
    void shouldKeepApprovalEntryOnGenericTimelinesWithoutDialogueTurnTtl() throws Exception {
        RecordingRedisTemplate redis = new RecordingRedisTemplate();
        MemoryEntryStorage storage = redisStorage(redis);

        storage.append("STORE-1", "SESSION-1", MemoryLayer.APPROVAL,
                "approval_ticket", "ticket", Map.of(), "trace-2");

        assertTrue(redis.zsetKeys.contains("dish:memory:STORE-1:timeline"));
        assertTrue(redis.zsetKeys.contains("dish:memory:STORE-1:session:SESSION-1:timeline"));
        assertEquals(null, redis.expiredKey);
    }

    @Test
    void shouldReadDialogueTurnFromDedicatedTimeline() throws Exception {
        RecordingRedisTemplate redis = new RecordingRedisTemplate();
        MemoryEntryStorage storage = redisStorage(redis);
        storage.append("STORE-1", "SESSION-1", MemoryLayer.SHORT_TERM_SESSION,
                "dialogue_turn", "turn", Map.of("orderId", "ORDER-1"), "trace-3");
        MemoryTimelineQueryStorage queryStorage = new MemoryTimelineQueryStorage();
        inject(queryStorage, "memoryEntryStorage", storage);

        var entries = queryStorage.queryEntries(new MemoryTimelineRequest(
                "STORE-1", "SESSION-1", "dialogue_turn", MemoryLayer.SHORT_TERM_SESSION,
                null, Map.of(), 12, "trace-query"));

        assertEquals(1, entries.size());
        assertEquals("ORDER-1", entries.get(0).metadata().get("orderId"));
    }

    private MemoryEntryStorage redisStorage(RecordingRedisTemplate redis) throws Exception {
        MemoryEntryStorage storage = new MemoryEntryStorage();
        inject(storage, "memoryMode", "redis");
        inject(storage, "redisTemplate", redis);
        inject(storage, "memoryVectorIndexStorage", new MemoryVectorIndexStorage());
        return storage;
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static class RecordingRedisTemplate extends StringRedisTemplate {
        private final List<String> zsetKeys = new ArrayList<>();
        private final Map<String, Set<String>> zsetMembers = new LinkedHashMap<>();
        private String expiredKey;
        private Duration expiry;
        private long sequence;

        @Override
        @SuppressWarnings("unchecked")
        public ValueOperations<String, String> opsForValue() {
            return (ValueOperations<String, String>) Proxy.newProxyInstance(
                    ValueOperations.class.getClassLoader(),
                    new Class<?>[]{ValueOperations.class},
                    (proxy, method, args) -> "increment".equals(method.getName()) ? ++sequence : null
            );
        }

        @Override
        @SuppressWarnings("unchecked")
        public ZSetOperations<String, String> opsForZSet() {
            return (ZSetOperations<String, String>) Proxy.newProxyInstance(
                    ZSetOperations.class.getClassLoader(),
                    new Class<?>[]{ZSetOperations.class},
                    (proxy, method, args) -> {
                        if ("add".equals(method.getName())) {
                            String key = (String) args[0];
                            zsetKeys.add(key);
                            zsetMembers.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add((String) args[1]);
                            return true;
                        }
                        if ("reverseRange".equals(method.getName())) {
                            return zsetMembers.getOrDefault((String) args[0], Set.of());
                        }
                        return null;
                    }
            );
        }

        @Override
        public Boolean expire(String key, Duration timeout) {
            expiredKey = key;
            expiry = timeout;
            return true;
        }
    }
}
