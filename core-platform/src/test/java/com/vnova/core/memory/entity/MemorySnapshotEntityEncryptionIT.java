package com.vnova.core.memory.entity;

import com.vnova.core.security.AesEncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * MemorySnapshotEntity — Encryption Field Contract Tests
 *
 * Validates that the `context` field is wired to EncryptedStringConverter
 * and that AES-256-GCM encryption/decryption round-trips correctly.
 *
 * NOTE: Full DB-level encryption-at-rest is covered in
 * DataProtectionFeatureTest.
 */
@DisplayName("MemorySnapshotEntity — Encryption Field Contracts")
class MemorySnapshotEntityEncryptionIT {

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
    @DisplayName("Given entity with context set, getContext() returns the exact value")
    void savesAndReturnsContextJson() {
        MemorySnapshotEntity entity = new MemorySnapshotEntity();
        entity.setId(UUID.randomUUID());
        entity.setTenantId(UUID.randomUUID());
        entity.setSessionId(UUID.randomUUID());
        entity.setContext("{\"foo\":\"bar\"}");
        entity.setCreatedAt(Instant.now());

        assertThat(entity.getContext()).isEqualTo("{\"foo\":\"bar\"}");
    }

    @Test
    @DisplayName("Given context encrypted via AesEncryptionUtil, stored value does NOT contain plaintext")
    void rawStoredValueIsEncrypted() {
        String plaintext = "sensitive-data";
        String encrypted = aes.encrypt(plaintext);

        // Simulate what EncryptedStringConverter.convertToDatabaseColumn() produces
        assertThat(encrypted).isNotEqualTo(plaintext);
        assertThat(encrypted).doesNotContain(plaintext);
        // AES-GCM output is Base64-encoded
        assertThat(encrypted).matches("^[A-Za-z0-9+/=]+$");
    }

    @Test
    @DisplayName("Given AES-encrypted context, decrypt() restores original JSON string")
    void decryptionRestoresOriginalContext() {
        String json = "{\"cart\":[\"item-1\",\"item-2\"],\"stage\":\"checkout\"}";
        String encrypted = aes.encrypt(json);
        String decrypted = aes.decrypt(encrypted);

        assertThat(decrypted).isEqualTo(json);
    }

    @Test
    @DisplayName("Given two encryptions of same context, ciphertexts differ (random IV)")
    void sameContextProducesDifferentCiphertexts() {
        String context = "{\"key\":\"value\"}";
        String ct1 = aes.encrypt(context);
        String ct2 = aes.encrypt(context);

        assertThat(ct1).isNotEqualTo(ct2);
    }

    @Test
    @DisplayName("MemorySnapshotEntity.context field has @Convert annotation")
    void contextFieldHasConvertAnnotation() throws NoSuchFieldException {
        var field = MemorySnapshotEntity.class.getDeclaredField("context");
        assertThat(field.isAnnotationPresent(jakarta.persistence.Convert.class))
                .as("context field must be annotated @Convert to enable at-rest encryption")
                .isTrue();
        var convert = field.getAnnotation(jakarta.persistence.Convert.class);
        assertThat(convert.converter().getSimpleName()).isEqualTo("EncryptedStringConverter");
    }

    @Test
    @DisplayName("MemorySnapshotEntity.tenantId field is UUID type — not String")
    void tenantIdFieldIsUuidType() throws NoSuchFieldException {
        var field = MemorySnapshotEntity.class.getDeclaredField("tenantId");
        assertThat(field.getType()).isEqualTo(UUID.class);
    }

    @Test
    @DisplayName("MemorySnapshotEntity.sessionId field is UUID type — not String")
    void sessionIdFieldIsUuidType() throws NoSuchFieldException {
        var field = MemorySnapshotEntity.class.getDeclaredField("sessionId");
        assertThat(field.getType()).isEqualTo(UUID.class);
    }
}
