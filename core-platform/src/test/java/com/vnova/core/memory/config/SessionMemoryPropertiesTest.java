package com.vnova.core.memory.config;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SessionMemoryProperties} — validates defaults,
 * convenience methods, and constraint annotations.
 */
class SessionMemoryPropertiesTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    @DisplayName("Default TTL should be 15 minutes")
    void defaultTtlShouldBeFifteenMinutes() {
        SessionMemoryProperties props = new SessionMemoryProperties();
        assertEquals(15, props.getTtlMinutes());
    }

    @Test
    @DisplayName("Default cleanup rate should be 5 minutes")
    void defaultCleanupRateShouldBeFiveMinutes() {
        SessionMemoryProperties props = new SessionMemoryProperties();
        assertEquals(5, props.getCleanupRateMinutes());
    }

    @Test
    @DisplayName("getTtlDuration() should return correct Duration")
    void getTtlDurationShouldReturnCorrectDuration() {
        SessionMemoryProperties props = new SessionMemoryProperties();
        props.setTtlMinutes(30);
        assertEquals(Duration.ofMinutes(30), props.getTtlDuration());
    }

    @Test
    @DisplayName("getCleanupRateDuration() should return correct Duration")
    void getCleanupRateDurationShouldReturnCorrectDuration() {
        SessionMemoryProperties props = new SessionMemoryProperties();
        props.setCleanupRateMinutes(10);
        assertEquals(Duration.ofMinutes(10), props.getCleanupRateDuration());
    }

    @Test
    @DisplayName("Validation should fail when ttlMinutes is zero")
    void validationShouldFailForZeroTtl() {
        SessionMemoryProperties props = new SessionMemoryProperties();
        props.setTtlMinutes(0);

        Set<ConstraintViolation<SessionMemoryProperties>> violations = validator.validate(props);
        assertFalse(violations.isEmpty(), "Zero TTL should trigger a validation error");
        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("ttlMinutes")));
    }

    @Test
    @DisplayName("Validation should fail when ttlMinutes is negative")
    void validationShouldFailForNegativeTtl() {
        SessionMemoryProperties props = new SessionMemoryProperties();
        props.setTtlMinutes(-5);

        Set<ConstraintViolation<SessionMemoryProperties>> violations = validator.validate(props);
        assertFalse(violations.isEmpty(), "Negative TTL should trigger a validation error");
    }

    @Test
    @DisplayName("Validation should fail when cleanupRateMinutes is zero")
    void validationShouldFailForZeroCleanupRate() {
        SessionMemoryProperties props = new SessionMemoryProperties();
        props.setCleanupRateMinutes(0);

        Set<ConstraintViolation<SessionMemoryProperties>> violations = validator.validate(props);
        assertFalse(violations.isEmpty(), "Zero cleanup rate should trigger a validation error");
        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("cleanupRateMinutes")));
    }

    @Test
    @DisplayName("Validation should pass for valid config values")
    void validationShouldPassForValidConfig() {
        SessionMemoryProperties props = new SessionMemoryProperties();
        props.setTtlMinutes(15);
        props.setCleanupRateMinutes(5);

        Set<ConstraintViolation<SessionMemoryProperties>> violations = validator.validate(props);
        assertTrue(violations.isEmpty(), "Valid config should not trigger any validation errors");
    }
}
