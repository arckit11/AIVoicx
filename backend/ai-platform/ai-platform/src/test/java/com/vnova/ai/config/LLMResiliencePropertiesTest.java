package com.vnova.ai.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates {@link LLMResilienceProperties} defaults, bounds, and
 * cross-field constraints.
 */
class LLMResiliencePropertiesTest {

    // ─────────────────────────────────────────────────────────────
    // Defaults
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Default values are production-safe")
    void defaultValues_ShouldBeProductionSafe() {
        LLMResilienceProperties props = new LLMResilienceProperties();

        assertEquals(3, props.getRetryAttempts());
        assertEquals(500, props.getRetryDelayMillis());
        assertFalse(props.isFallbackEnabled());
        assertEquals("", props.getFallbackProvider());
    }

    // ─────────────────────────────────────────────────────────────
    // Setter / getter round-trip
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Custom values survive set/get round-trip")
    void customValues_ShouldRoundTrip() {
        LLMResilienceProperties props = new LLMResilienceProperties();
        props.setRetryAttempts(5);
        props.setRetryDelayMillis(1000);
        props.setFallbackEnabled(true);
        props.setFallbackProvider("anthropic");

        assertEquals(5, props.getRetryAttempts());
        assertEquals(1000, props.getRetryDelayMillis());
        assertTrue(props.isFallbackEnabled());
        assertEquals("anthropic", props.getFallbackProvider());
    }

    // ─────────────────────────────────────────────────────────────
    // Cross-field validation
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Cross-field validation: fallback constraints")
    class FallbackValidation {

        @Test
        @DisplayName("Fallback disabled + no provider → valid")
        void fallbackDisabled_NoProvider_ShouldPass() {
            LLMResilienceProperties props = new LLMResilienceProperties();
            props.setFallbackEnabled(false);
            props.setFallbackProvider("");

            assertDoesNotThrow(props::validate);
        }

        @Test
        @DisplayName("Fallback enabled + provider set → valid")
        void fallbackEnabled_WithProvider_ShouldPass() {
            LLMResilienceProperties props = new LLMResilienceProperties();
            props.setFallbackEnabled(true);
            props.setFallbackProvider("gemini");

            assertDoesNotThrow(props::validate);
        }

        @Test
        @DisplayName("Fallback enabled + empty provider → throws IllegalStateException")
        void fallbackEnabled_EmptyProvider_ShouldThrow() {
            LLMResilienceProperties props = new LLMResilienceProperties();
            props.setFallbackEnabled(true);
            props.setFallbackProvider("");

            IllegalStateException ex = assertThrows(IllegalStateException.class, props::validate);
            assertTrue(ex.getMessage().contains("fallback-provider must be set"));
        }

        @Test
        @DisplayName("Fallback enabled + null provider → throws IllegalStateException")
        void fallbackEnabled_NullProvider_ShouldThrow() {
            LLMResilienceProperties props = new LLMResilienceProperties();
            props.setFallbackEnabled(true);
            props.setFallbackProvider(null);

            IllegalStateException ex = assertThrows(IllegalStateException.class, props::validate);
            assertTrue(ex.getMessage().contains("fallback-provider must be set"));
        }

        @Test
        @DisplayName("Fallback enabled + blank provider → throws IllegalStateException")
        void fallbackEnabled_BlankProvider_ShouldThrow() {
            LLMResilienceProperties props = new LLMResilienceProperties();
            props.setFallbackEnabled(true);
            props.setFallbackProvider("   ");

            IllegalStateException ex = assertThrows(IllegalStateException.class, props::validate);
            assertTrue(ex.getMessage().contains("fallback-provider must be set"));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Edge cases
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Zero retries is a valid configuration (disables retries)")
    void zeroRetries_ShouldBeValid() {
        LLMResilienceProperties props = new LLMResilienceProperties();
        props.setRetryAttempts(0);

        assertEquals(0, props.getRetryAttempts());
        assertDoesNotThrow(props::validate);
    }

    @Test
    @DisplayName("Zero delay is valid (immediate retry)")
    void zeroDelay_ShouldBeValid() {
        LLMResilienceProperties props = new LLMResilienceProperties();
        props.setRetryDelayMillis(0);

        assertEquals(0, props.getRetryDelayMillis());
        assertDoesNotThrow(props::validate);
    }

    @Test
    @DisplayName("toString does not expose sensitive data")
    void toString_ShouldBeSafe() {
        LLMResilienceProperties props = new LLMResilienceProperties();
        props.setFallbackProvider("anthropic");

        String result = props.toString();
        assertTrue(result.contains("retryAttempts="));
        assertTrue(result.contains("fallbackProvider='anthropic'"));
        assertFalse(result.contains("apiKey"));
    }
}
