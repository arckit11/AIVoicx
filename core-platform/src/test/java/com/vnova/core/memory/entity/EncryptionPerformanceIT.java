package com.vnova.core.memory.entity;

import com.vnova.core.security.AesEncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Encryption Performance — Sanity Check
 *
 * Verifies that AES-256-GCM encryption/decryption of realistic memory payloads
 * completes within acceptable time bounds at volume (100 records in < 5
 * seconds).
 *
 * Uses AesEncryptionUtil directly — no @SpringBootTest or JPA required.
 */
@DisplayName("EncryptionPerformanceIT — AES-256-GCM throughput sanity check")
class EncryptionPerformanceIT {

    private static final byte[] KEY_BYTES = new byte[32];

    static {
        for (int i = 0; i < 32; i++)
            KEY_BYTES[i] = (byte) (i + 1);
    }

    private AesEncryptionUtil aes;

    @BeforeEach
    void setUp() {
        aes = new AesEncryptionUtil(KEY_BYTES);
    }

    @Test
    @DisplayName("Given 100 ConversationTurn payloads, encrypt+decrypt all in under 5 seconds")
    void performanceSanityCheck() {
        List<ConversationTurnEntity> turns = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            ConversationTurnEntity entity = new ConversationTurnEntity();
            entity.setId(UUID.randomUUID());
            entity.setTenantId(UUID.nameUUIDFromBytes(("tenantPerf").getBytes()));
            entity.setSessionId(UUID.nameUUIDFromBytes(("sessPerf").getBytes()));
            entity.setRole("user");
            entity.setTurnType("message");
            entity.setContent("perf-test-" + i);
            entity.setCreatedAt(Instant.now());
            turns.add(entity);
        }

        long start = System.currentTimeMillis();

        // Simulate what the converter does on write (encrypt) and read (decrypt)
        List<String> ciphertexts = turns.stream()
                .map(t -> aes.encrypt(t.getContent()))
                .toList();
        List<String> decrypted = ciphertexts.stream()
                .map(aes::decrypt)
                .toList();

        long elapsed = System.currentTimeMillis() - start;

        // All 100 records must decrypt correctly
        assertThat(decrypted).hasSize(100);
        for (int i = 0; i < 100; i++) {
            assertThat(decrypted.get(i)).isEqualTo("perf-test-" + i);
        }

        // Must complete within 5 seconds
        assertThat(elapsed)
                .as("AES-256-GCM must encrypt+decrypt 100 records in under 5 seconds (actual: %dms)", elapsed)
                .isLessThan(5000L);
    }

    @Test
    @DisplayName("Given 50 MemorySnapshot payloads (large JSON), encrypt+decrypt all in under 5 seconds")
    void largePayloadPerformanceSanityCheck() {
        // Simulate a realistic memory snapshot: ~2KB JSON context
        String largeJson = "{\"context\":"
                + "\"x\".repeat(2000)".replace("\"x\".repeat(2000)", "\"" + "x".repeat(2000) + "\"") + "}";

        long start = System.currentTimeMillis();

        List<String> ciphertexts = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            ciphertexts.add(aes.encrypt(largeJson));
        }
        List<String> decrypted = new ArrayList<>();
        for (String ct : ciphertexts) {
            decrypted.add(aes.decrypt(ct));
        }

        long elapsed = System.currentTimeMillis() - start;

        assertThat(decrypted).hasSize(50)
                .allMatch(d -> d.equals(largeJson));

        assertThat(elapsed)
                .as("Large payload (2KB) AES-256-GCM must process 50 records in under 5 seconds (actual: %dms)",
                        elapsed)
                .isLessThan(5000L);
    }
}
