package com.example.dish.memory.support;

import com.example.dish.control.memory.user.model.UserProfile;
import com.example.dish.control.platform.model.EvaluationObservation;
import com.example.dish.control.platform.model.QualityReport;
import com.example.dish.memory.platform.PlatformGovernanceStore;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.Instant;
import java.util.Map;
import java.util.List;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserMemoryCodecTest {

    @Test
    void shouldRoundTripSupportedUserMemoryType() {
        UserProfile profile = new UserProfile("STORE_A", "USER_1", Map.of(), 1,
                "SESSION_1", "TRACE_1", Instant.EPOCH, Instant.EPOCH.plusSeconds(60));

        String encoded = UserMemoryCodec.encode(profile);
        UserProfile decoded = UserMemoryCodec.decode(encoded, UserProfile.class);

        assertTrue(encoded.startsWith("{"));
        assertTrue(encoded.contains("\"schemaVersion\":1"));
        assertEquals(profile, decoded);
    }

    @Test
    void shouldRoundTripSupportedPlatformEvaluationFact() {
        QualityReport report = new QualityReport("STORE_A", "RUN_1", "DATASET_1", 1, 1, 1, 10);
        PlatformGovernanceStore.EvaluationRunFact fact = new PlatformGovernanceStore.EvaluationRunFact(
                report,
                List.of(new EvaluationObservation("CASE_1", "CHAT", "CHAT", true, 10, "TRACE_CASE")),
                "OP_1",
                "TRACE_1");

        PlatformGovernanceStore.EvaluationRunFact decoded = UserMemoryCodec.decode(
                UserMemoryCodec.encode(fact), PlatformGovernanceStore.EvaluationRunFact.class);

        assertEquals(fact, decoded);
    }

    @Test
    void shouldReadSupportedLegacyPayloadDuringMigration() {
        UserProfile profile = new UserProfile("STORE_A", "USER_1", Map.of(), 1,
                "SESSION_1", "TRACE_1", Instant.EPOCH, Instant.EPOCH.plusSeconds(60));

        UserProfile decoded = UserMemoryCodec.decode(legacyPayload(profile), UserProfile.class);

        assertEquals(profile, decoded);
    }

    @Test
    void shouldRejectUnexpectedSerializedTypeBeforeReadObjectRuns() {
        UnexpectedPayload.readObjectCalled = false;
        String payload = legacyPayload(new UnexpectedPayload());

        assertThrows(IllegalStateException.class, () -> UserMemoryCodec.decode(payload, Object.class));
        assertFalse(UnexpectedPayload.readObjectCalled);
    }

    @Test
    void shouldRejectOversizedJsonPayloadBeforeMapping() {
        String payload = "{\"schemaVersion\":1,\"payload\":\"" + "x".repeat(4 * 1024 * 1024) + "\"}";

        assertThrows(IllegalStateException.class, () -> UserMemoryCodec.decode(payload, Object.class));
    }

    private String legacyPayload(Serializable value) {
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream();
             ObjectOutputStream output = new ObjectOutputStream(buffer)) {
            output.writeObject(value);
            return Base64.getEncoder().encodeToString(buffer.toByteArray());
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
    }

    private static final class UnexpectedPayload implements Serializable {
        private static boolean readObjectCalled;

        private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
            readObjectCalled = true;
            input.defaultReadObject();
        }
    }
}
