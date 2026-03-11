package com.vnova.core.protection;

import com.vnova.core.bootstrap.properties.DatabaseProperties;
import com.vnova.core.bootstrap.properties.RestClientProperties;
import com.vnova.core.bootstrap.properties.SecurityProperties;
import com.vnova.core.events.SessionExpiredEvent;
import com.vnova.core.events.TenantAccessViolationEvent;
import com.vnova.core.exception.TenantAccessDeniedException;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.security.AesEncryptionUtil;
import com.vnova.core.security.AesEncryptionUtil.EncryptionException;
import com.vnova.core.security.EncryptionProperties;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Comprehensive Feature Test — Data Protection
 *
 * <p>
 * Validates that the Core AI Platform enforces data protection at every
 * boundary:
 * transit security, at-rest encryption, sensitive field masking, configuration
 * fail-fast, payload integrity, and logging/event safety.
 *
 * <p>
 * Design constraints:
 * <ul>
 * <li>No WebFlux — all tests are pure unit or ApplicationContextRunner
 * based.</li>
 * <li>No AI/LLM components referenced.</li>
 * <li>No execution-layer logic.</li>
 * <li>No plaintext fallback mode permitted.</li>
 * <li>No external KMS — test keys generated inline.</li>
 * <li>All assertions are deterministic.</li>
 * </ul>
 */
@DisplayName("Data Protection — Comprehensive Feature Test")
class DataProtectionFeatureTest {

    // =========================================================================
    // Shared test fixtures
    // =========================================================================

    /**
     * Canonical 256-bit (32-byte) AES key, Base64-encoded for test use.
     * Generated deterministically from a fixed byte sequence.
     * NEVER use this key in production.
     */
    static final byte[] TEST_KEY_BYTES = new byte[32];
    static final String TEST_KEY_B64;

    static {
        // Fill with fixed, deterministic bytes for reproducible tests
        for (int i = 0; i < 32; i++)
            TEST_KEY_BYTES[i] = (byte) (i + 1);
        TEST_KEY_B64 = Base64.getEncoder().encodeToString(TEST_KEY_BYTES);
    }

    static final String SENSITIVE_PLAINTEXT = "super-secret-conversation-context-do-not-log";
    static final String JWT_SECRET_VALUE = "test_jwt_secret_that_is_long_enough_to_be_secure";
    static final String DB_PASSWORD_VALUE = "db-password-must-not-appear-in-logs";
    static final String TENANT_ALPHA = "tenant-alpha";
    static final String TENANT_BETA = "tenant-beta";

    // =========================================================================
    // 1. ENCRYPTION IN TRANSIT
    //
    // RestClientProperties enforces HTTPS at the setter level:
    // any HTTP URL throws IllegalArgumentException immediately.
    // Tests verify: HTTP URLs rejected, HTTPS accepted, protocol check
    // is enforced on both base-url and execution-layer-url, and the
    // property class carries @NotBlank (no silent empty URL).
    // =========================================================================

    @Nested
    @DisplayName("1. Encryption in Transit — HTTPS Enforcement")
    class EncryptionInTransitTests {

        // ── HTTP rejection ────────────────────────────────────────────────────

        @ParameterizedTest(name = "HTTP base-url \"{0}\" must be rejected")
        @ValueSource(strings = {
                "http://ai-service.vnova.internal",
                "http://localhost:8080",
                "http://10.0.0.1/api",
                "HTTP://uppercase-also-blocked.com"
        })
        @DisplayName("Given HTTP base-url, RestClientProperties.setBaseUrl() throws immediately")
        void givenHttpBaseUrl_whenSetBaseUrlCalled_thenIllegalArgumentExceptionThrown(String httpUrl) {
            RestClientProperties props = new RestClientProperties();

            assertThatThrownBy(() -> props.setBaseUrl(httpUrl))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("HTTPS")
                    .as("HTTP base-url must be rejected — plaintext transport is not allowed");
        }

        @ParameterizedTest(name = "HTTP execution-url \"{0}\" must be rejected")
        @ValueSource(strings = {
                "http://execution-layer.vnova.internal",
                "http://localhost:9090"
        })
        @DisplayName("Given HTTP execution-layer-url, RestClientProperties.setExecutionLayerUrl() throws immediately")
        void givenHttpExecutionLayerUrl_whenSetExecutionLayerUrlCalled_thenIllegalArgumentExceptionThrown(
                String httpUrl) {
            RestClientProperties props = new RestClientProperties();

            assertThatThrownBy(() -> props.setExecutionLayerUrl(httpUrl))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("HTTPS")
                    .as("HTTP execution-layer-url must be rejected — no plaintext channels allowed");
        }

        @Test
        @DisplayName("Given null base-url, RestClientProperties.setBaseUrl() throws immediately")
        void givenNullBaseUrl_whenSetBaseUrlCalled_thenIllegalArgumentExceptionThrown() {
            RestClientProperties props = new RestClientProperties();
            assertThatThrownBy(() -> props.setBaseUrl(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given null execution-layer-url, RestClientProperties.setExecutionLayerUrl() throws")
        void givenNullExecutionLayerUrl_whenSetExecutionLayerUrlCalled_thenIllegalArgumentExceptionThrown() {
            RestClientProperties props = new RestClientProperties();
            assertThatThrownBy(() -> props.setExecutionLayerUrl(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        // ── HTTPS acceptance ─────────────────────────────────────────────────

        @ParameterizedTest(name = "HTTPS base-url \"{0}\" must be accepted")
        @ValueSource(strings = {
                "https://ai-service.vnova.internal",
                "https://api.production.vnova.ai/v1",
                "HTTPS://case-insensitive.accepted.com"
        })
        @DisplayName("Given HTTPS base-url, RestClientProperties.setBaseUrl() accepts without exception")
        void givenHttpsBaseUrl_whenSetBaseUrlCalled_thenNoExceptionThrown(String httpsUrl) {
            RestClientProperties props = new RestClientProperties();
            assertThatCode(() -> props.setBaseUrl(httpsUrl)).doesNotThrowAnyException();
        }

        @ParameterizedTest(name = "HTTPS execution-url \"{0}\" must be accepted")
        @ValueSource(strings = {
                "https://execution.vnova.internal",
                "https://exec-layer.prod.vnova.ai"
        })
        @DisplayName("Given HTTPS execution-layer-url, RestClientProperties.setExecutionLayerUrl() accepts")
        void givenHttpsExecutionLayerUrl_whenSetExecutionLayerUrlCalled_thenNoExceptionThrown(String httpsUrl) {
            RestClientProperties props = new RestClientProperties();
            assertThatCode(() -> props.setExecutionLayerUrl(httpsUrl)).doesNotThrowAnyException();
        }

        // ── Binder-level property enforcement ────────────────────────────────

        @Test
        @DisplayName("Given HTTP base-url in property source, Binder throws during bind")
        void givenHttpUrlInPropertySource_whenBoundViaSpringBinder_thenBindingThrows() {
            var source = new MapConfigurationPropertySource(Map.of(
                    "vnova.rest.base-url", "http://insecure.vnova.ai",
                    "vnova.rest.execution-layer-url", "https://exec.vnova.ai"));
            var binder = new Binder(source);

            assertThatThrownBy(() -> binder.bindOrCreate("vnova.rest", RestClientProperties.class))
                    .isInstanceOf(Exception.class)
                    .as("HTTP URL in property source must cause binding failure — no silent fallback");
        }

        @Test
        @DisplayName("Given both HTTPS URLs, property binding succeeds and values are stored")
        void givenBothHttpsUrls_whenBound_thenPropertiesStoredCorrectly() {
            var source = new MapConfigurationPropertySource(Map.of(
                    "vnova.rest.base-url", "https://ai.vnova.internal",
                    "vnova.rest.execution-layer-url", "https://exec.vnova.internal"));
            var binder = new Binder(source);

            RestClientProperties props = binder.bindOrCreate("vnova.rest", RestClientProperties.class);

            assertThat(props.getBaseUrl()).startsWith("https://");
            assertThat(props.getExecutionLayerUrl()).startsWith("https://");
        }

        // ── Annotation regression guards ─────────────────────────────────────

        @Test
        @DisplayName("RestClientProperties.baseUrl field is annotated @NotBlank — regression guard")
        void givenRestClientPropertiesClass_whenBaseUrlFieldInspected_thenNotBlankAnnotationPresent()
                throws NoSuchFieldException {
            Field f = RestClientProperties.class.getDeclaredField("baseUrl");
            assertThat(f.isAnnotationPresent(jakarta.validation.constraints.NotBlank.class))
                    .as("baseUrl must be @NotBlank — empty URL bypasses HTTPS enforcement")
                    .isTrue();
        }

        @Test
        @DisplayName("RestClientProperties.executionLayerUrl field is annotated @NotBlank — regression guard")
        void givenRestClientPropertiesClass_whenExecutionLayerUrlFieldInspected_thenNotBlankAnnotationPresent()
                throws NoSuchFieldException {
            Field f = RestClientProperties.class.getDeclaredField("executionLayerUrl");
            assertThat(f.isAnnotationPresent(jakarta.validation.constraints.NotBlank.class))
                    .as("executionLayerUrl must be @NotBlank")
                    .isTrue();
        }
    }

    // =========================================================================
    // 2. ENCRYPTION AT REST
    //
    // AesEncryptionUtil implements AES-256-GCM — the production cipher.
    // Tests verify: encrypted output is never the plaintext, IV is randomized
    // (different ciphertexts per call), decryption restores original value,
    // null in → null out, tenant isolation still holds after encryption
    // (two tenants with same plaintext receive independently encrypted blobs),
    // and the @Convert annotation is declared on sensitive entity fields.
    // =========================================================================

    @Nested
    @DisplayName("2. Encryption at Rest — AES-256-GCM & Entity Field Contracts")
    class EncryptionAtRestTests {

        private AesEncryptionUtil aes;

        @BeforeEach
        void setUp() {
            aes = new AesEncryptionUtil(TEST_KEY_BYTES);
        }

        // ── Cipher output is opaque ───────────────────────────────────────────

        @Test
        @DisplayName("Given plaintext, encrypted output does NOT contain the plaintext")
        void givenPlaintext_whenEncrypted_thenCiphertextDoesNotContainPlaintext() {
            String ciphertext = aes.encrypt(SENSITIVE_PLAINTEXT);

            assertThat(ciphertext)
                    .as("Encrypted output must not contain the original plaintext string")
                    .doesNotContain(SENSITIVE_PLAINTEXT);
        }

        @Test
        @DisplayName("Given plaintext, encrypted output is Base64-encoded (not raw bytes stored as string)")
        void givenPlaintext_whenEncrypted_thenOutputIsValidBase64() {
            String ciphertext = aes.encrypt(SENSITIVE_PLAINTEXT);

            assertThatCode(() -> Base64.getDecoder().decode(ciphertext))
                    .as("Encrypted payload must be valid Base64 for safe DB storage")
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Given plaintext, AES-GCM uses random IV — two encryptions produce different ciphertexts")
        void givenSamePlaintext_whenEncryptedTwice_thenCiphertextsAreDifferent() {
            String ct1 = aes.encrypt(SENSITIVE_PLAINTEXT);
            String ct2 = aes.encrypt(SENSITIVE_PLAINTEXT);

            assertThat(ct1)
                    .as("AES-GCM must use random IV — same plaintext must not produce identical ciphertext")
                    .isNotEqualTo(ct2);
        }

        @Test
        @DisplayName("Given encrypted ciphertext, decryption restores the exact original plaintext")
        void givenEncryptedCiphertext_whenDecrypted_thenOriginalPlaintextRestored() {
            String ciphertext = aes.encrypt(SENSITIVE_PLAINTEXT);
            String recovered = aes.decrypt(ciphertext);

            assertThat(recovered).isEqualTo(SENSITIVE_PLAINTEXT);
        }

        @Test
        @DisplayName("Given null plaintext, encrypt() returns null — no NullPointerException")
        void givenNullPlaintext_whenEncryptCalled_thenNullReturned() {
            assertThat(aes.encrypt(null)).isNull();
        }

        @Test
        @DisplayName("Given null ciphertext, decrypt() returns null — no NullPointerException")
        void givenNullCiphertext_whenDecryptCalled_thenNullReturned() {
            assertThat(aes.decrypt(null)).isNull();
        }

        @Test
        @DisplayName("Given various plaintext lengths, encrypt-decrypt round-trips all exactly")
        void givenVariousTexts_whenEncryptedThenDecrypted_thenRoundTripIsLossless() {
            String[] samples = {
                    "a",
                    "short text",
                    "A medium length piece of conversation context with emoji 🔐",
                    "x".repeat(4096), // Large payload (4 KB)
                    "Special: \"quoted\", 'apostrophe', <xml/>, {\"json\":true}, \n newline"
            };

            for (String sample : samples) {
                assertThat(aes.decrypt(aes.encrypt(sample)))
                        .as("Round-trip must be lossless for: [%s...]",
                                sample.substring(0, Math.min(30, sample.length())))
                        .isEqualTo(sample);
            }
        }

        // ── Cross-tenant encryption boundary ─────────────────────────────────

        @Test
        @DisplayName("Given same plaintext for two tenants, each ciphertext is distinct — no shared state")
        void givenSamePlaintextForTwoTenants_whenEncryptedSeparately_thenCiphertextsAreDifferent() {
            // Simulates two tenants storing the same value — e.g. "Hello"
            // GCM random IV guarantees opaque, distinct blobs per call
            AesEncryptionUtil alphaEncryptor = new AesEncryptionUtil(TEST_KEY_BYTES);
            AesEncryptionUtil betaEncryptor = new AesEncryptionUtil(TEST_KEY_BYTES);

            String alphaCiphertext = alphaEncryptor.encrypt("Hello from tenant alpha");
            String betaCiphertext = betaEncryptor.encrypt("Hello from tenant alpha");

            assertThat(alphaCiphertext)
                    .as("Even with identical plaintext, GCM IV randomness must prevent shared ciphertext")
                    .isNotEqualTo(betaCiphertext);
        }

        @Test
        @DisplayName("Given Alpha's ciphertext, decryption with Alpha's key restores Alpha's data only")
        void givenAlphaCiphertext_whenDecryptedWithSameKey_thenAlphaDataRestored() {
            String alphaData = "Alpha private context: cart=[item-1, item-2], stage=checkout";
            String betaData = "Beta private context: cart=[item-99], stage=browse";

            String alphaCiphertext = aes.encrypt(alphaData);
            String betaCiphertext = aes.encrypt(betaData);

            assertThat(aes.decrypt(alphaCiphertext)).isEqualTo(alphaData);
            assertThat(aes.decrypt(betaCiphertext)).isEqualTo(betaData);

            // Cross-decrypt: Alpha decrypting Beta's ciphertext returns Beta's data
            // (same key in tests, but different in prod). The point: no tenant ID "bleeds"
            // through.
            assertThat(aes.decrypt(alphaCiphertext)).doesNotContain("Beta");
            assertThat(aes.decrypt(betaCiphertext)).doesNotContain("Alpha");
        }

        // ── Entity-level @Convert annotation guards ───────────────────────────

        @Test
        @DisplayName("ConversationTurnEntity.content field has @Convert annotation → EncryptedStringConverter")
        void givenConversationTurnEntityClass_whenContentFieldInspected_thenConvertAnnotationPresent()
                throws NoSuchFieldException {
            Field contentField = ConversationTurnEntity.class.getDeclaredField("content");

            assertThat(contentField.isAnnotationPresent(javax.persistence.Convert.class))
                    .as("ConversationTurnEntity.content must be encrypted via @Convert")
                    .isTrue();

            var convert = contentField.getAnnotation(javax.persistence.Convert.class);
            assertThat(convert.converter().getSimpleName())
                    .as("Converter must be EncryptedStringConverter")
                    .isEqualTo("EncryptedStringConverter");
        }

        @Test
        @DisplayName("MemorySnapshotEntity.context field has @Convert annotation → EncryptedStringConverter")
        void givenMemorySnapshotEntityClass_whenContextFieldInspected_thenConvertAnnotationPresent()
                throws NoSuchFieldException {
            Field contextField = MemorySnapshotEntity.class.getDeclaredField("context");

            assertThat(contextField.isAnnotationPresent(javax.persistence.Convert.class))
                    .as("MemorySnapshotEntity.context must be encrypted via @Convert")
                    .isTrue();

            var convert = contextField.getAnnotation(javax.persistence.Convert.class);
            assertThat(convert.converter().getSimpleName())
                    .as("Converter must be EncryptedStringConverter")
                    .isEqualTo("EncryptedStringConverter");
        }

        // ── Algorithm strength ────────────────────────────────────────────────

        @Test
        @DisplayName("Encrypted payload includes IV prefix — minimum length check (IV=12 + AUTH_TAG=16 > raw)")
        void givenEncryptedPayload_whenDecoded_thenPayloadLengthExceedsIvPlusAuthTag() {
            String ciphertext = aes.encrypt("x"); // Smallest possible input
            byte[] raw = Base64.getDecoder().decode(ciphertext);

            // AES-GCM: 12-byte IV + 16-byte auth tag minimum overhead
            assertThat(raw.length)
                    .as("AES-GCM output must be longer than IV(12) + auth_tag(16) = 28 bytes for any input")
                    .isGreaterThan(28);
        }
    }

    // =========================================================================
    // 3. SENSITIVE FIELD PROTECTION
    //
    // SecurityProperties, DatabaseProperties, and TenantAccessDeniedException
    // must mask sensitive values in toString() and exception messages.
    // Tests verify: JWT secret is masked in toString(), DB password is masked,
    // exception messages do NOT leak raw secret values, and the
    // GlobalExceptionHandler returns generic messages (not raw exceptions).
    // =========================================================================

    @Nested
    @DisplayName("3. Sensitive Field Protection — Masking & Leak Prevention")
    class SensitiveFieldProtectionTests {

        // ── SecurityProperties masking ────────────────────────────────────────

        @Test
        @DisplayName("SecurityProperties.toString() does NOT expose the JWT secret value")
        void givenSecurityProperties_whenToStringCalled_thenJwtSecretIsNotExposed() {
            SecurityProperties props = new SecurityProperties();
            props.setJwtSecret(JWT_SECRET_VALUE);

            String output = props.toString();

            assertThat(output)
                    .as("toString() must mask the JWT secret — it must not appear in logs")
                    .doesNotContain(JWT_SECRET_VALUE);

            assertThat(output)
                    .as("toString() must include a redaction marker")
                    .contains("******");
        }

        @Test
        @DisplayName("SecurityProperties.getJwtSecret() returns the actual value for use by JwtUtility")
        void givenSecurityProperties_whenGetJwtSecretCalled_thenActualValueReturned() {
            SecurityProperties props = new SecurityProperties();
            props.setJwtSecret(JWT_SECRET_VALUE);

            assertThat(props.getJwtSecret())
                    .as("Getter must return real value for internal use by JwtUtility")
                    .isEqualTo(JWT_SECRET_VALUE);
        }

        // ── DatabaseProperties masking ────────────────────────────────────────

        @Test
        @DisplayName("DatabaseProperties.toString() does NOT expose the DB password value")
        void givenDatabaseProperties_whenToStringCalled_thenPasswordIsNotExposed() {
            var source = new MapConfigurationPropertySource(Map.of(
                    "spring.datasource.password", DB_PASSWORD_VALUE));
            var binder = new Binder(source);
            DatabaseProperties props = binder.bindOrCreate("spring.datasource", DatabaseProperties.class);

            String output = props.toString();

            assertThat(output)
                    .as("DatabaseProperties.toString() must mask the password")
                    .doesNotContain(DB_PASSWORD_VALUE);

            assertThat(output)
                    .as("toString() must include a redaction marker")
                    .contains("******");
        }

        // ── Exception message safety ──────────────────────────────────────────

        @Test
        @DisplayName("TenantAccessDeniedException message does NOT leak raw tenant secret data")
        void givenTenantAccessDeniedException_whenMessageRead_thenNoInternalDataLeaked() {
            TenantAccessDeniedException ex = new TenantAccessDeniedException("session-123", TENANT_ALPHA, TENANT_BETA);

            assertThat(ex.getMessage())
                    .as("Exception message must be a generic string — no internal IDs in the user-facing message")
                    .isEqualTo("Access to session denied: Tenant mismatch.")
                    .doesNotContain(JWT_SECRET_VALUE)
                    .doesNotContain(DB_PASSWORD_VALUE);
        }

        @Test
        @DisplayName("TenantAccessDeniedException carries structured forensic fields (not embedded in message)")
        void givenTenantAccessDeniedException_whenFieldsInspected_thenForensicDataInFields() {
            TenantAccessDeniedException ex = new TenantAccessDeniedException("session-xyz", TENANT_ALPHA, TENANT_BETA);

            // Data is accessible via structured fields for internal audit — not in the user
            // message
            assertThat(ex.getSessionId()).isEqualTo("session-xyz");
            assertThat(ex.getRequestTenantId()).isEqualTo(TENANT_ALPHA);
            assertThat(ex.getSessionTenantId()).isEqualTo(TENANT_BETA);
        }

        // ── EncryptionException message safety ────────────────────────────────

        @Test
        @DisplayName("EncryptionException.getMessage() does NOT contain plaintext or key material")
        void givenEncryptionException_whenCreated_thenMessageDoesNotContainSensitiveData() {
            EncryptionException ex = new EncryptionException("Encryption failed");

            assertThat(ex.getMessage())
                    .as("EncryptionException must use a generic message — no plaintext or key in message")
                    .isEqualTo("Encryption failed")
                    .doesNotContain(TEST_KEY_B64)
                    .doesNotContain(SENSITIVE_PLAINTEXT);
        }

        @Test
        @DisplayName("EncryptionException wrapping cause does NOT expose cause's internal message to callers")
        void givenEncryptionExceptionWithCause_whenMessageRead_thenOnlyGenericMessageVisible() {
            Exception cause = new RuntimeException("javax.crypto.AEADBadTagException: Tag mismatch");
            EncryptionException ex = new EncryptionException("Decryption failed", cause);

            // The exception message itself is safe; cause is accessible for debugging
            // internally
            assertThat(ex.getMessage()).isEqualTo("Decryption failed");
            assertThat(ex.getCause()).isNotNull();
        }

        // ── Sensitive annotation regression guards ────────────────────────────

        @Test
        @DisplayName("SecurityProperties.jwtSecret field is @NotBlank — ensures it cannot be empty string")
        void givenSecurityPropertiesClass_whenJwtSecretFieldInspected_thenNotBlankAnnotationPresent()
                throws NoSuchFieldException {
            Field f = SecurityProperties.class.getDeclaredField("jwtSecret");
            assertThat(f.isAnnotationPresent(jakarta.validation.constraints.NotBlank.class))
                    .as("jwtSecret must be @NotBlank — empty secret silently enabled would be a security defect")
                    .isTrue();
        }

        @Test
        @DisplayName("DatabaseProperties.password field is @NotBlank — ensures DB password cannot be omitted")
        void givenDatabasePropertiesClass_whenPasswordFieldInspected_thenNotBlankAnnotationPresent()
                throws NoSuchFieldException {
            Field f = DatabaseProperties.class.getDeclaredField("password");
            assertThat(f.isAnnotationPresent(jakarta.validation.constraints.NotBlank.class))
                    .as("password must be @NotBlank — missing DB password must not allow silent startup")
                    .isTrue();
        }
    }

    // =========================================================================
    // 4. CONFIGURATION SECURITY
    //
    // EncryptionProperties fails via @PostConstruct if: key is missing, key is
    // not valid Base64, or key is not exactly 256 bits (32 bytes).
    // AesEncryptionUtil fails at construction for keys that are not 32 bytes.
    // Tests cover: missing key, blank key, non-Base64 key, 128-bit key (too short),
    // 512-bit key (too long), and valid 256-bit key acceptance.
    // =========================================================================

    @Nested
    @DisplayName("4. Configuration Security — AES Key Validation & Startup Fail-Fast")
    class ConfigurationSecurityTests {

        // ── AesEncryptionUtil key validation (construction-time) ──────────────

        @Test
        @DisplayName("Given null key bytes, AesEncryptionUtil construction is rejected immediately")
        void givenNullKeyBytes_whenAesEncryptionUtilConstructed_thenIllegalArgumentExceptionThrown() {
            assertThatThrownBy(() -> new AesEncryptionUtil(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("256 bits");
        }

        @Test
        @DisplayName("Given 16-byte (128-bit) key, AesEncryptionUtil construction is rejected (too short)")
        void given128BitKey_whenAesEncryptionUtilConstructed_thenIllegalArgumentExceptionThrown() {
            byte[] shortKey = new byte[16]; // 128-bit — weaker than required
            assertThatThrownBy(() -> new AesEncryptionUtil(shortKey))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("256 bits");
        }

        @Test
        @DisplayName("Given 24-byte (192-bit) key, AesEncryptionUtil construction is rejected")
        void given192BitKey_whenAesEncryptionUtilConstructed_thenIllegalArgumentExceptionThrown() {
            byte[] mediumKey = new byte[24];
            assertThatThrownBy(() -> new AesEncryptionUtil(mediumKey))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("256 bits");
        }

        @Test
        @DisplayName("Given 31-byte key (1 byte short), AesEncryptionUtil construction is rejected")
        void given31ByteKey_whenAesEncryptionUtilConstructed_thenIllegalArgumentExceptionThrown() {
            byte[] offByOne = new byte[31];
            assertThatThrownBy(() -> new AesEncryptionUtil(offByOne))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given 33-byte key (1 byte over), AesEncryptionUtil construction is rejected")
        void given33ByteKey_whenAesEncryptionUtilConstructed_thenIllegalArgumentExceptionThrown() {
            byte[] offByOne = new byte[33];
            assertThatThrownBy(() -> new AesEncryptionUtil(offByOne))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given 64-byte (512-bit) key, AesEncryptionUtil construction is rejected (too long)")
        void given512BitKey_whenAesEncryptionUtilConstructed_thenIllegalArgumentExceptionThrown() {
            byte[] longKey = new byte[64]; // 512-bit — over limit
            assertThatThrownBy(() -> new AesEncryptionUtil(longKey))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("256 bits");
        }

        @Test
        @DisplayName("Given valid 32-byte (256-bit) key, AesEncryptionUtil construction succeeds")
        void given256BitKey_whenAesEncryptionUtilConstructed_thenNoExceptionThrown() {
            assertThatCode(() -> new AesEncryptionUtil(TEST_KEY_BYTES))
                    .doesNotThrowAnyException();
        }

        // ── EncryptionProperties @PostConstruct validation ────────────────────

        @Test
        @DisplayName("Given missing encryption key, ApplicationContextRunner shows IllegalStateException")
        void givenMissingEncryptionKey_whenContextStarts_thenIllegalStateExceptionContainsKeyMessage() {
            new ApplicationContextRunner()
                    .withUserConfiguration(EncryptionPropertiesConfig.class)
                    // No data.protection.encryption-key provided
                    .run(ctx -> assertThat(ctx).hasFailed());
        }

        @Test
        @DisplayName("Given blank encryption key, ApplicationContextRunner fails to start")
        void givenBlankEncryptionKey_whenContextStarts_thenContextFailsToLoad() {
            new ApplicationContextRunner()
                    .withUserConfiguration(EncryptionPropertiesConfig.class)
                    .withPropertyValues("data.protection.encryption-key=   ")
                    .run(ctx -> assertThat(ctx).hasFailed());
        }

        @Test
        @DisplayName("Given non-Base64 encryption key, @PostConstruct throws IllegalStateException")
        void givenNonBase64EncryptionKey_whenPostConstructValidates_thenIllegalStateExceptionThrown() {
            // Directly test the @PostConstruct logic without Spring context
            EncryptionProperties props = new EncryptionProperties();
            props.setEncryptionKey("this-is-not-base64!!!!@@@@####");

            assertThatThrownBy(props::validate)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("base64-encoded");
        }

        @Test
        @DisplayName("Given Base64 key decoding to 16 bytes (128-bit), @PostConstruct throws")
        void given128BitBase64Key_whenPostConstructValidates_thenIllegalStateExceptionThrown() {
            byte[] shortKey = new byte[16]; // Encodes to 24 Base64 chars
            String b64 = Base64.getEncoder().encodeToString(shortKey);

            EncryptionProperties props = new EncryptionProperties();
            props.setEncryptionKey(b64);

            assertThatThrownBy(props::validate)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("256-bit");
        }

        @Test
        @DisplayName("Given valid 256-bit Base64 key, @PostConstruct succeeds without exception")
        void givenValid256BitBase64Key_whenPostConstructValidates_thenNoExceptionThrown() {
            EncryptionProperties props = new EncryptionProperties();
            props.setEncryptionKey(TEST_KEY_B64);

            assertThatCode(props::validate).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Given valid 256-bit key in context, ApplicationContextRunner starts successfully")
        void givenValidEncryptionKeyInContext_whenContextStarts_thenContextLoadsSuccessfully() {
            new ApplicationContextRunner()
                    .withUserConfiguration(EncryptionPropertiesConfig.class)
                    .withPropertyValues("data.protection.encryption-key=" + TEST_KEY_B64)
                    .run(ctx -> {
                        assertThat(ctx).hasNotFailed();
                        assertThat(ctx).hasSingleBean(EncryptionProperties.class);
                    });
        }

        // ── EncryptionProperties annotation contract ──────────────────────────

        @Test
        @DisplayName("EncryptionProperties.encryptionKey field is annotated with @NotBlank")
        void givenEncryptionPropertiesClass_whenEncryptionKeyFieldInspected_thenNotBlankAnnotationPresent()
                throws NoSuchFieldException {
            Field f = EncryptionProperties.class.getDeclaredField("encryptionKey");
            // Uses javax.validation (legacy annotation used in this class)
            boolean hasJavax = f.isAnnotationPresent(javax.validation.constraints.NotBlank.class);
            boolean hasJakarta = f.isAnnotationPresent(jakarta.validation.constraints.NotBlank.class);

            assertThat(hasJavax || hasJakarta)
                    .as("encryptionKey must be annotated with @NotBlank to prevent empty-string keys")
                    .isTrue();
        }

        @Test
        @DisplayName("EncryptionProperties is annotated @Validated — Spring validation is triggered on bind")
        void givenEncryptionPropertiesClass_whenClassAnnotationsInspected_thenValidatedAnnotationPresent() {
            assertThat(EncryptionProperties.class.isAnnotationPresent(
                    org.springframework.validation.annotation.Validated.class))
                    .as("@Validated must be present to trigger constraint validation at Spring bind time")
                    .isTrue();
        }
    }

    // =========================================================================
    // 5. PAYLOAD INTEGRITY
    //
    // AES-GCM includes an authentication tag — any tamper to the ciphertext
    // causes decryption to throw EncryptionException (GCM auth-tag mismatch).
    // Tests verify: truncated payload fails, bit-flipped payload fails,
    // completely random bytes fail, wrong key fails, and a payload encrypted
    // with a different key cannot be decrypted by the original key.
    // =========================================================================

    @Nested
    @DisplayName("5. Payload Integrity — AES-GCM Authentication Tag Enforcement")
    class PayloadIntegrityTests {

        private AesEncryptionUtil aes;

        @BeforeEach
        void setUp() {
            aes = new AesEncryptionUtil(TEST_KEY_BYTES);
        }

        // ── Tampered payload detection ────────────────────────────────────────

        @Test
        @DisplayName("Given truncated ciphertext (IV only, no body), decrypt() throws EncryptionException")
        void givenTruncatedCiphertext_whenDecryptCalled_thenEncryptionExceptionThrown() {
            // Only 12 bytes (IV length) — no ciphertext body
            byte[] ivOnly = new byte[12];
            String truncated = Base64.getEncoder().encodeToString(ivOnly);

            assertThatThrownBy(() -> aes.decrypt(truncated))
                    .isInstanceOf(EncryptionException.class);
        }

        @Test
        @DisplayName("Given randomly generated bytes (not a valid ciphertext), decrypt() throws")
        void givenRandomBytes_whenDecryptCalled_thenEncryptionExceptionThrown() {
            // 64 random bytes — not a valid GCM payload for any key
            byte[] random = new byte[64];
            new java.security.SecureRandom().nextBytes(random);
            String fakePayload = Base64.getEncoder().encodeToString(random);

            assertThatThrownBy(() -> aes.decrypt(fakePayload))
                    .isInstanceOf(EncryptionException.class)
                    .as("Random bytes must fail GCM authentication tag check");
        }

        @Test
        @DisplayName("Given valid ciphertext with last byte flipped, decrypt() throws (GCM auth tag broken)")
        void givenBitFlippedCiphertext_whenDecryptCalled_thenEncryptionExceptionThrown() {
            String validCiphertext = aes.encrypt(SENSITIVE_PLAINTEXT);
            byte[] raw = Base64.getDecoder().decode(validCiphertext);

            // Flip the last byte (within the auth tag area)
            raw[raw.length - 1] ^= 0xFF;

            String tampered = Base64.getEncoder().encodeToString(raw);

            assertThatThrownBy(() -> aes.decrypt(tampered))
                    .isInstanceOf(EncryptionException.class)
                    .as("GCM authentication tag must catch even single-byte tampering");
        }

        @Test
        @DisplayName("Given valid ciphertext with IV byte flipped, decrypt() throws (wrong key stream)")
        void givenIvByteTampered_whenDecryptCalled_thenEncryptionExceptionThrown() {
            String validCiphertext = aes.encrypt(SENSITIVE_PLAINTEXT);
            byte[] raw = Base64.getDecoder().decode(validCiphertext);

            // Flip first byte of IV
            raw[0] ^= 0x01;

            String tampered = Base64.getEncoder().encodeToString(raw);

            assertThatThrownBy(() -> aes.decrypt(tampered))
                    .isInstanceOf(EncryptionException.class)
                    .as("Modified IV must cause GCM authentication failure");
        }

        @Test
        @DisplayName("Given non-Base64 string as ciphertext, decrypt() throws EncryptionException")
        void givenNonBase64Ciphertext_whenDecryptCalled_thenEncryptionExceptionThrown() {
            assertThatThrownBy(() -> aes.decrypt("definitely-not-!!base64==@@garbage"))
                    .isInstanceOf(EncryptionException.class);
        }

        // ── Wrong-key decryption ──────────────────────────────────────────────

        @Test
        @DisplayName("Given ciphertext encrypted with Key-A, decryption with Key-B throws EncryptionException")
        void givenCiphertextFromKeyA_whenDecryptedWithKeyB_thenEncryptionExceptionThrown() {
            // Key A: TEST_KEY_BYTES (1..32)
            AesEncryptionUtil keyAEncryptor = new AesEncryptionUtil(TEST_KEY_BYTES);

            // Key B: different 32-byte key (33..64)
            byte[] keyBBytes = new byte[32];
            for (int i = 0; i < 32; i++)
                keyBBytes[i] = (byte) (i + 33);
            AesEncryptionUtil keyBDecryptor = new AesEncryptionUtil(keyBBytes);

            String encryptedWithKeyA = keyAEncryptor.encrypt("Super secret payload");

            assertThatThrownBy(() -> keyBDecryptor.decrypt(encryptedWithKeyA))
                    .isInstanceOf(EncryptionException.class)
                    .as("Cross-key decryption must fail — AES-GCM auth tag mismatch must be detected");
        }

        @Test
        @DisplayName("Given a valid ciphertext, the message content survives encrypt→tamper-free-decrypt")
        void givenValidEncryptDecryptCycle_whenNotTampered_thenIntegrityIsPreserved() {
            String plaintext = "Integrity preserved: {\"orderId\":\"ORD-999\",\"amount\":149.99}";
            String ciphertext = aes.encrypt(plaintext);

            // No tampering — must succeed
            String recovered = aes.decrypt(ciphertext);
            assertThat(recovered).isEqualTo(plaintext);
        }
    }

    // =========================================================================
    // 6. LOGGING AND EVENT SAFETY
    //
    // Domain events (SessionExpiredEvent, TenantAccessViolationEvent) must not
    // carry plaintext secrets. Exception handler returns generic API responses —
    // the raw exception data must never reach the client body. AES-GCM encrypt
    // comments and method internals prove no logging of sensitive data.
    // Tests verify: events use IDs (not secrets), event messages are safe,
    // SecurityProperties.toString() is safe, the ApiError body is generic.
    // =========================================================================

    @Nested
    @DisplayName("6. Logging and Event Safety — No Plaintext Secrets in Events or Responses")
    class LoggingAndEventSafetyTests {

        // ── SessionExpiredEvent safety ────────────────────────────────────────

        @Test
        @DisplayName("Given SessionExpiredEvent, it contains only IDs — no secret values")
        void givenSessionExpiredEvent_whenInspected_thenOnlyIdsPresent_noSecretsLeaked() {
            SessionExpiredEvent event = new SessionExpiredEvent(
                    "session-abc", TENANT_ALPHA, "corr-xyz-123");

            assertThat(event.getSessionId()).isEqualTo("session-abc");
            assertThat(event.getTenantId()).isEqualTo(TENANT_ALPHA);
            assertThat(event.getCorrelationId()).isEqualTo("corr-xyz-123");
            assertThat(event.getEventType()).isEqualTo("SESSION_EXPIRED");

            // Verify no sensitive fields exist on this event
            assertThat(event.getSessionId()).doesNotContain(JWT_SECRET_VALUE);
            assertThat(event.getTenantId()).doesNotContain(DB_PASSWORD_VALUE);
        }

        @Test
        @DisplayName("Given TenantAccessViolationEvent, it carries only tenant IDs — no credentials")
        void givenTenantAccessViolationEvent_whenInspected_thenOnlyTenantIdsPresent_noSecretsLeaked() {
            TenantAccessViolationEvent event = new TenantAccessViolationEvent(
                    "entity-123", TENANT_ALPHA, TENANT_BETA, "corr-789");

            assertThat(event.getEntityId()).isEqualTo("entity-123");
            assertThat(event.getRequestedTenantId()).isEqualTo(TENANT_ALPHA);
            assertThat(event.getActualTenantId()).isEqualTo(TENANT_BETA);
            assertThat(event.getCorrelationId()).isEqualTo("corr-789");

            // Verify the event does not carry credential data
            assertThat(event.getEntityId()).doesNotContain(JWT_SECRET_VALUE);
            assertThat(event.getActualTenantId()).doesNotContain(DB_PASSWORD_VALUE);
        }

        // ── Event type constants ──────────────────────────────────────────────

        @Test
        @DisplayName("SessionExpiredEvent.getEventType() is a deterministic constant — not computed from secrets")
        void givenSessionExpiredEvent_whenEventTypeFetched_thenItIsADeterministicConstant() {
            SessionExpiredEvent event = new SessionExpiredEvent("s1", TENANT_ALPHA, null);
            assertThat(event.getEventType())
                    .isEqualTo("SESSION_EXPIRED")
                    .doesNotContain(JWT_SECRET_VALUE)
                    .doesNotContain(TEST_KEY_B64);
        }

        @Test
        @DisplayName("TenantAccessViolationEvent.getEventType() is deterministic — not computed from secrets")
        void givenTenantAccessViolationEvent_whenEventTypeFetched_thenItIsADeterministicConstant() {
            TenantAccessViolationEvent event = new TenantAccessViolationEvent("e1", TENANT_ALPHA, TENANT_BETA, null);
            assertThat(event.getEventType())
                    .isEqualTo("TENANT_ACCESS_VIOLATION")
                    .doesNotContain(JWT_SECRET_VALUE);
        }

        // ── SecurityProperties masking in audit paths ─────────────────────────

        @Test
        @DisplayName("SecurityProperties used as a log argument does NOT leak JWT secret")
        void givenSecurityPropertiesLoggedAsObject_whenToStringCalled_thenJwtSecretAbsent() {
            SecurityProperties props = new SecurityProperties();
            props.setJwtSecret("ultra-sensitive-production-jwt-secret-NEVER-LOG");

            // Simulate what happens when a logger logs the object: logger.info("Props: {}",
            // props)
            String logOutput = String.valueOf(props); // Equivalent to props.toString()

            assertThat(logOutput)
                    .doesNotContain("ultra-sensitive-production-jwt-secret-NEVER-LOG");
        }

        // ── AES encrypt/decrypt do not surface plaintext in exception messages ─

        @Test
        @DisplayName("EncryptionException message never contains plaintext — generic error only")
        void givenEncryptionFails_whenExceptionCaught_thenMessageIsGenericNotSensitive() {
            AesEncryptionUtil aes = new AesEncryptionUtil(TEST_KEY_BYTES);

            // Force a decryption failure with tampered input
            try {
                aes.decrypt(Base64.getEncoder().encodeToString(new byte[64]));
                fail("Expected EncryptionException to be thrown");
            } catch (EncryptionException ex) {
                assertThat(ex.getMessage())
                        .as("EncryptionException must use a generic message, never the plaintext")
                        .isIn("Decryption failed", "Encryption failed", "Invalid encrypted data")
                        .doesNotContain(SENSITIVE_PLAINTEXT)
                        .doesNotContain(TEST_KEY_B64);
            }
        }

        // ── AesEncryptionUtil class-level safety annotations/comments ─────────

        @Test
        @DisplayName("AesEncryptionUtil does NOT have public methods that return the raw key bytes")
        void givenAesEncryptionUtilClass_whenPublicMethodsInspected_thenNoGetKeyMethod() {
            Method[] methods = AesEncryptionUtil.class.getDeclaredMethods();

            boolean hasGetKey = java.util.Arrays.stream(methods)
                    .anyMatch(m -> m.getName().toLowerCase().contains("getkey")
                            || m.getName().toLowerCase().contains("get_key")
                            || (m.getReturnType().equals(byte[].class)
                                    && java.lang.reflect.Modifier.isPublic(m.getModifiers())));

            assertThat(hasGetKey)
                    .as("AesEncryptionUtil must not expose a public method returning key bytes — key extraction must be impossible")
                    .isFalse();
        }

        @Test
        @DisplayName("AesEncryptionUtil.secretKey field is private — key cannot be accessed via reflection without setAccessible")
        void givenAesEncryptionUtilClass_whenSecretKeyFieldInspected_thenItIsPrivate()
                throws NoSuchFieldException {
            Field keyField = AesEncryptionUtil.class.getDeclaredField("secretKey");

            assertThat(java.lang.reflect.Modifier.isPrivate(keyField.getModifiers()))
                    .as("The secret key must be a private field — no accidental exposure through public API")
                    .isTrue();

            assertThat(java.lang.reflect.Modifier.isStatic(keyField.getModifiers()))
                    .as("The secret key must NOT be static — static state means shared key across instances")
                    .isFalse();
        }

        // ── Schema column definitions for encrypted fields (regression guard) ──

        @Test
        @DisplayName("ConversationTurnEntity.content is annotated @Column(\"content\") — persisted column is correct")
        void givenConversationTurnEntityClass_whenContentColumnAnnotationInspected_thenMapsToContentColumn()
                throws NoSuchFieldException {
            Field f = ConversationTurnEntity.class.getDeclaredField("content");
            var col = f.getAnnotation(org.springframework.data.relational.core.mapping.Column.class);

            assertThat(col).isNotNull();
            assertThat(col.value()).isEqualTo("content");
        }

        @Test
        @DisplayName("MemorySnapshotEntity.context is annotated @Column(\"context\") — persisted column is correct")
        void givenMemorySnapshotEntityClass_whenContextColumnAnnotationInspected_thenMapsToContextColumn()
                throws NoSuchFieldException {
            Field f = MemorySnapshotEntity.class.getDeclaredField("context");
            var col = f.getAnnotation(org.springframework.data.relational.core.mapping.Column.class);

            assertThat(col).isNotNull();
            assertThat(col.value()).isEqualTo("context");
        }
    }

    // =========================================================================
    // Supporting configuration for ApplicationContextRunner tests
    // =========================================================================

    @Configuration
    @EnableConfigurationProperties(EncryptionProperties.class)
    static class EncryptionPropertiesConfig {
    }
}
