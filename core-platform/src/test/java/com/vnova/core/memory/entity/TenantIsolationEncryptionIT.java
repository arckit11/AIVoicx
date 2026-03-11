package com.vnova.core.memory.entity;

import com.vnova.core.security.AesEncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.vnova.core.memory.repository.InMemoryConversationRepository;

import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tenant Isolation + Encryption — Contract Tests
 *
 * Validates that tenant isolation holds for ConversationTurnEntity when content
 * is stored/retrieved with encryption applied. Uses
 * InMemoryConversationRepository
 * (already existing test double) — no @SpringBootTest required.
 */
@DisplayName("TenantIsolationEncryptionIT — Isolation holds after encryption")
class TenantIsolationEncryptionIT {

    private static final byte[] KEY_BYTES = new byte[32];

    static {
        for (int i = 0; i < 32; i++)
            KEY_BYTES[i] = (byte) (i + 1);
    }

    private AesEncryptionUtil aes;
    private InMemoryConversationRepository conversationRepo;

    private static final UUID TENANT_C = UUID.nameUUIDFromBytes("tenantC".getBytes());
    private static final UUID TENANT_D = UUID.nameUUIDFromBytes("tenantD".getBytes());
    private static final UUID SESSION_5 = UUID.nameUUIDFromBytes("sess5".getBytes());

    @BeforeEach
    void setUp() {
        aes = new AesEncryptionUtil(KEY_BYTES);
        conversationRepo = new InMemoryConversationRepository();
    }

    @Test
    @DisplayName("Given tenant-C's encrypted turn, tenant-D cannot read it via findByTenantId+sessionId query")
    void tenantFilteringWorksWithEncryption() {
        // Simulate what the converter would do: store encrypted content
        String encryptedContent = aes.encrypt("tenant-specific");

        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setId(UUID.nameUUIDFromBytes("turn3".getBytes()));
        entity.setTenantId(TENANT_C);
        entity.setSessionId(SESSION_5);
        entity.setRole("user");
        entity.setTurnType("message");
        entity.setContent(encryptedContent); // stored as encrypted in DB
        entity.setCreatedAt(Instant.now());
        conversationRepo.save(entity).block();

        // Tenant-C CAN retrieve and decrypt their own turns
        List<ConversationTurnEntity> tenantCResult = conversationRepo
                .findByTenantIdAndSessionIdOrderByCreatedAtAsc(TENANT_C, SESSION_5)
                .collectList().block();

        assertThat(tenantCResult).hasSize(1);
        // After converter decrypts on read — verifies round-trip
        assertThat(aes.decrypt(tenantCResult.get(0).getContent())).isEqualTo("tenant-specific");

        // Tenant-D gets EMPTY — tenant boundary holds regardless of encryption
        List<ConversationTurnEntity> tenantDResult = conversationRepo
                .findByTenantIdAndSessionIdOrderByCreatedAtAsc(TENANT_D, SESSION_5)
                .collectList().block();

        assertThat(tenantDResult).isEmpty();
    }

    @Test
    @DisplayName("Given two tenants storing same plaintext, their ciphertexts are distinct (GCM random IV)")
    void sameContentEncryptedDifferentlyPerTenant() {
        String sharedPlaintext = "checkout-context";

        String tenantCCiphertext = aes.encrypt(sharedPlaintext);
        String tenantDCiphertext = aes.encrypt(sharedPlaintext);

        // GCM random IV means same plaintext produces different ciphertexts
        assertThat(tenantCCiphertext).isNotEqualTo(tenantDCiphertext);

        // Both decrypt to same plaintext — integrity preserved per tenant
        assertThat(aes.decrypt(tenantCCiphertext)).isEqualTo(sharedPlaintext);
        assertThat(aes.decrypt(tenantDCiphertext)).isEqualTo(sharedPlaintext);
    }

    @Test
    @DisplayName("Given tenant-C's stored encrypted content, tenant-D cannot decrypt it with wrong key")
    void crossTenantDecryptionFailsWithDifferentKey() {
        // Tenant-C key (KEY_BYTES)
        AesEncryptionUtil tenantCKey = new AesEncryptionUtil(KEY_BYTES);

        // Tenant-D key (different 32 bytes)
        byte[] keyD = new byte[32];
        for (int i = 0; i < 32; i++)
            keyD[i] = (byte) (i + 50);
        AesEncryptionUtil tenantDKey = new AesEncryptionUtil(keyD);

        String tenantCData = tenantCKey.encrypt("tenant-C private data");

        // Tenant-D attempting to decrypt tenant-C's data with their own key must fail
        assertThat(org.assertj.core.api.ThrowableAssert.catchThrowable(
                () -> tenantDKey.decrypt(tenantCData)))
                .isInstanceOf(AesEncryptionUtil.EncryptionException.class)
                .as("Cross-tenant decryption must fail — GCM auth-tag mismatch");
    }
}
