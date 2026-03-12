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
 * ConversationTurnEntity — Encryption Field Contract Tests
 *
 * Validates that the `content` field is wired to EncryptedStringConverter
 * and that AES-256-GCM encryption/decryption round-trips correctly at the
 * object layer (no Spring context required — pure unit tests against the entity
 * + crypto util).
 *
 * NOTE: Full DB-level encryption-at-rest is covered in
 * DataProtectionFeatureTest.
 */
@DisplayName("ConversationTurnEntity — Encryption Field Contracts")
class ConversationTurnEntityEncryptionIT {

    private static final byte[] KEY_BYTES = new byte[32];
    private static final String KEY_B64;

    static {
        for (int i = 0; i < 32; i++)
            KEY_BYTES[i] = (byte) (i + 1);
        KEY_B64 = Base64.getEncoder().encodeToString(KEY_BYTES);
    }

    private AesEncryptionUtil aes;

    @BeforeEach
    void setUp() {
        aes = new AesEncryptionUtil(KEY_BYTES);
    }

    @Test
    @DisplayName("Given entity with content set, getContent() returns the exact plaintext")
    void savesAndReturnsContent() {
        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setId(UUID.randomUUID());
        entity.setTenantId(UUID.randomUUID());
        entity.setSessionId(UUID.randomUUID());
        entity.setRole("user");
        entity.setTurnType("message");
        entity.setContent("hello-world");
        entity.setCreatedAt(Instant.now());

        assertThat(entity.getContent()).isEqualTo("hello-world");
    }

    @Test
    @DisplayName("Given content encrypted via AesEncryptionUtil, stored value does NOT match plaintext")
    void rawStoredValueIsEncrypted() {
        String plaintext = "super-secret";
        String encrypted = aes.encrypt(plaintext);

        // Simulate what EncryptedStringConverter.convertToDatabaseColumn() produces
        assertThat(encrypted).isNotEqualTo(plaintext);
        assertThat(encrypted).doesNotContain(plaintext);
        // AES-GCM output is Base64-encoded
        assertThat(encrypted).matches("^[A-Za-z0-9+/=]+$");
    }

    @Test
    @DisplayName("Given AES-encrypted content, decrypt() restores original plaintext")
    void decryptionRestoresOriginalContent() {
        String plaintext = "turn content: {\"action\":\"add-to-cart\",\"productId\":\"P-999\"}";
        String encrypted = aes.encrypt(plaintext);
        String decrypted = aes.decrypt(encrypted);

        assertThat(decrypted).isEqualTo(plaintext);
    }

    @Test
    @DisplayName("Given two encryptions of same content, ciphertexts differ (random IV)")
    void sameContentProducesDifferentCiphertexts() {
        String content = "hello-world";
        String ct1 = aes.encrypt(content);
        String ct2 = aes.encrypt(content);

        assertThat(ct1).isNotEqualTo(ct2);
    }

    @Test
    @DisplayName("ConversationTurnEntity.content field has @Convert annotation")
    void contentFieldHasConvertAnnotation() throws NoSuchFieldException {
        var field = ConversationTurnEntity.class.getDeclaredField("content");
        assertThat(field.isAnnotationPresent(jakarta.persistence.Convert.class))
                .as("content field must be annotated @Convert to enable at-rest encryption")
                .isTrue();
        var convert = field.getAnnotation(jakarta.persistence.Convert.class);
        assertThat(convert.converter().getSimpleName()).isEqualTo("EncryptedStringConverter");
    }

    @Test
    @DisplayName("ConversationTurnEntity.tenantId field is UUID type — not String")
    void tenantIdFieldIsUuidType() throws NoSuchFieldException {
        var field = ConversationTurnEntity.class.getDeclaredField("tenantId");
        assertThat(field.getType()).isEqualTo(UUID.class);
    }

    @Test
    @DisplayName("ConversationTurnEntity.sessionId field is UUID type — not String")
    void sessionIdFieldIsUuidType() throws NoSuchFieldException {
        var field = ConversationTurnEntity.class.getDeclaredField("sessionId");
        assertThat(field.getType()).isEqualTo(UUID.class);
    }
}
