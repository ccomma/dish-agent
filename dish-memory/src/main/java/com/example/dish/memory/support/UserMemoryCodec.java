package com.example.dish.memory.support;

import java.io.*;
import java.util.Base64;

/** 用户记忆稳定二进制载荷编解码器，Redis 仅保存 Base64 文本。 */
public final class UserMemoryCodec {
    private UserMemoryCodec() { }
    public static String encode(Serializable value) {
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream(); ObjectOutputStream output = new ObjectOutputStream(buffer)) {
            output.writeObject(value);
            return Base64.getEncoder().encodeToString(buffer.toByteArray());
        } catch (IOException ex) { throw new IllegalStateException("用户记忆编码失败", ex); }
    }
    public static <T> T decode(String payload, Class<T> type) {
        if (payload == null || payload.isBlank()) return null;
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(payload)))) {
            return type.cast(input.readObject());
        } catch (IOException | ClassNotFoundException | ClassCastException ex) { throw new IllegalStateException("用户记忆解码失败", ex); }
    }
}
