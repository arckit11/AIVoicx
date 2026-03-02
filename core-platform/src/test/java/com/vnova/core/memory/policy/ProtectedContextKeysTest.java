package com.vnova.core.memory.policy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProtectedContextKeysTest {

    private ProtectedContextKeys keys;

    @BeforeEach
    void setUp() {
        keys = new ProtectedContextKeys(new ProtectedContextProperties());
    }

    @Test
    void shouldRecogniseAllDefaultProtectedKeys() {
        assertTrue(keys.isProtected("cartState"));
        assertTrue(keys.isProtected("checkoutStage"));
        assertTrue(keys.isProtected("paymentIntent"));
        assertTrue(keys.isProtected("orderConfirmation"));
        assertTrue(keys.isProtected("systemFlags"));
    }

    @Test
    void shouldRejectNonProtectedKeys() {
        assertFalse(keys.isProtected("conversationTopic"));
        assertFalse(keys.isProtected("lastQuestion"));
        assertFalse(keys.isProtected(null));
    }

    @Test
    void shouldMergeCustomProtectedKeys() {
        ProtectedContextProperties props = new ProtectedContextProperties();
        props.setProtectedKeys(List.of("loyaltyPoints", "subscriptionTier"));
        ProtectedContextKeys custom = new ProtectedContextKeys(props);

        // Defaults still protected
        assertTrue(custom.isProtected("cartState"));
        // Custom keys also protected
        assertTrue(custom.isProtected("loyaltyPoints"));
        assertTrue(custom.isProtected("subscriptionTier"));
    }

    @Test
    void shouldFilterProtectedFromMap() {
        Map<String, Object> context = Map.of(
                "cartState", List.of("item-1"),
                "conversationTopic", "shoes",
                "paymentIntent", "pi_123");

        Map<String, Object> protectedOnly = keys.filterProtected(context);
        assertEquals(2, protectedOnly.size());
        assertTrue(protectedOnly.containsKey("cartState"));
        assertTrue(protectedOnly.containsKey("paymentIntent"));
        assertFalse(protectedOnly.containsKey("conversationTopic"));
    }

    @Test
    void shouldFilterPrunableFromMap() {
        Map<String, Object> context = Map.of(
                "cartState", List.of("item-1"),
                "conversationTopic", "shoes",
                "lastQuestion", "what size?");

        Map<String, Object> prunableOnly = keys.filterPrunable(context);
        assertEquals(2, prunableOnly.size());
        assertTrue(prunableOnly.containsKey("conversationTopic"));
        assertTrue(prunableOnly.containsKey("lastQuestion"));
        assertFalse(prunableOnly.containsKey("cartState"));
    }

    @Test
    void shouldHandleEmptyAndNullMaps() {
        assertEquals(Map.of(), keys.filterProtected(null));
        assertEquals(Map.of(), keys.filterProtected(Map.of()));
        assertEquals(Map.of(), keys.filterPrunable(null));
        assertEquals(Map.of(), keys.filterPrunable(Map.of()));
    }

    @Test
    void shouldReturnUnmodifiableSet() {
        assertThrows(UnsupportedOperationException.class,
                () -> keys.getAll().add("hacked"));
    }
}
