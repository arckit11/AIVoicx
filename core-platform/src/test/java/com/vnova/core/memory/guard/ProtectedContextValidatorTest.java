package com.vnova.core.memory.guard;

import com.vnova.core.memory.policy.ProtectedContextKeys;
import com.vnova.core.memory.policy.ProtectedContextProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProtectedContextValidatorTest {

    private ProtectedContextValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ProtectedContextValidator(
                new ProtectedContextKeys(new ProtectedContextProperties()));
    }

    // ── sanitizeUpdates ──

    @Test
    void shouldAllowNonNullUpdatesToProtectedKeys() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("cartState", "updated-cart");
        updates.put("conversationTopic", "shoes");

        Map<String, Object> sanitized = validator.sanitizeUpdates(updates);
        assertEquals(2, sanitized.size());
        assertEquals("updated-cart", sanitized.get("cartState"));
    }

    @Test
    void shouldBlockNullAssignmentToProtectedKeys() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("cartState", null); // Protected — should be blocked
        updates.put("conversationTopic", null); // Not protected — allowed
        updates.put("paymentIntent", "pi_456"); // Protected, non-null — allowed

        Map<String, Object> sanitized = validator.sanitizeUpdates(updates);
        assertEquals(2, sanitized.size());
        assertFalse(sanitized.containsKey("cartState"), "Null cartState should be stripped");
        assertTrue(sanitized.containsKey("conversationTopic"), "Non-protected null should pass through");
        assertEquals("pi_456", sanitized.get("paymentIntent"));
    }

    @Test
    void shouldReturnEmptyMapForNullOrEmptyUpdates() {
        assertEquals(Map.of(), validator.sanitizeUpdates(null));
        assertEquals(Map.of(), validator.sanitizeUpdates(Map.of()));
    }

    // ── preserveProtectedOnClear ──

    @Test
    void shouldPreserveProtectedKeysOnClear() {
        Map<String, Object> existing = Map.of(
                "cartState", "active-cart",
                "conversationTopic", "shoes",
                "systemFlags", Map.of("vip", true));

        Map<String, Object> preserved = validator.preserveProtectedOnClear(existing);
        assertEquals(2, preserved.size());
        assertTrue(preserved.containsKey("cartState"));
        assertTrue(preserved.containsKey("systemFlags"));
        assertFalse(preserved.containsKey("conversationTopic"));
    }

    @Test
    void shouldReturnEmptyWhenNoProtectedKeysExist() {
        Map<String, Object> existing = Map.of(
                "conversationTopic", "shoes",
                "lastQuestion", "what size?");

        Map<String, Object> preserved = validator.preserveProtectedOnClear(existing);
        assertTrue(preserved.isEmpty());
    }

    @Test
    void shouldReturnEmptyForNullOrEmptyContext() {
        assertEquals(Map.of(), validator.preserveProtectedOnClear(null));
        assertEquals(Map.of(), validator.preserveProtectedOnClear(Map.of()));
    }
}
