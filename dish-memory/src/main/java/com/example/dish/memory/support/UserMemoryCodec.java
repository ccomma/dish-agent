package com.example.dish.memory.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** 用户记忆版本化 JSON 编解码器，并受限兼容历史 Base64 载荷。 */
public final class UserMemoryCodec {
    private static final int SCHEMA_VERSION = 1;
    private static final long MAX_BYTES = 4 * 1024 * 1024;
    private static final long MAX_REFERENCES = 100_000;
    private static final long MAX_DEPTH = 32;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

    private UserMemoryCodec() { }

    public static String encode(Serializable value) {
        try {
            String payload = OBJECT_MAPPER.writeValueAsString(new Envelope(SCHEMA_VERSION, value));
            ensurePayloadSize(payload);
            return payload;
        } catch (IOException ex) { throw new IllegalStateException("用户记忆编码失败", ex); }
    }

    public static <T> T decode(String payload, Class<T> type) {
        if (payload == null || payload.isBlank()) return null;
        ensurePayloadSize(payload);
        if (payload.stripLeading().startsWith("{")) return decodeJson(payload, type);
        return decodeLegacy(payload, type);
    }

    private static <T> T decodeJson(String payload, Class<T> type) {
        try {
            JsonNode envelope = OBJECT_MAPPER.readTree(payload);
            if (envelope.path("schemaVersion").asInt(-1) != SCHEMA_VERSION || !envelope.has("payload")) {
                throw new IllegalStateException("用户记忆 schemaVersion 不兼容");
            }
            return OBJECT_MAPPER.treeToValue(envelope.get("payload"), type);
        } catch (IOException ex) {
            throw new IllegalStateException("用户记忆解码失败", ex);
        }
    }

    private static <T> T decodeLegacy(String payload, Class<T> type) {
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(payload)))) {
            input.setObjectInputFilter(UserMemoryCodec::filterSerializedType);
            return type.cast(input.readObject());
        } catch (IOException | ClassNotFoundException | ClassCastException ex) { throw new IllegalStateException("用户记忆解码失败", ex); }
    }

    /** Redis 内容不可信，只允许当前稳定存储合同所需的 JDK 值类型和领域 DTO。 */
    private static ObjectInputFilter.Status filterSerializedType(ObjectInputFilter.FilterInfo info) {
        if (info.streamBytes() > MAX_BYTES || info.references() > MAX_REFERENCES || info.depth() > MAX_DEPTH) {
            return ObjectInputFilter.Status.REJECTED;
        }
        Class<?> type = info.serialClass();
        if (type == null) return ObjectInputFilter.Status.UNDECIDED;
        while (type.isArray()) type = type.getComponentType();
        if (type.isPrimitive()) return ObjectInputFilter.Status.ALLOWED;

        String name = type.getName();
        if (name.startsWith("java.lang.") || name.startsWith("java.time.") || name.startsWith("java.util.")
                || name.startsWith("com.example.dish.control.memory.user.model.")
                || name.startsWith("com.example.dish.control.platform.model.")
                || name.startsWith("com.example.dish.memory.platform.PlatformGovernanceStore$")) {
            return ObjectInputFilter.Status.ALLOWED;
        }
        return ObjectInputFilter.Status.REJECTED;
    }

    private static void ensurePayloadSize(String payload) {
        if (payload.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new IllegalStateException("用户记忆载荷超过大小上限");
        }
    }

    private record Envelope(int schemaVersion, Object payload) { }
}
