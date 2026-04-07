package com.vnova.core.resilience;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogger;

class DecisionResolverTest {

    private final ExecutionStepLogger logger = mock(ExecutionStepLogger.class);
    private final DecisionResolver resolver = new DecisionResolver(logger);

    DecisionResolverTest() {
        when(logger.logStep(
                any(),
                any(),
                any(),
                any(Integer.class),
                any(),
                any(),
                any(),
                any(),
                any())).thenReturn(mock(ExecutionStepLog.class));
    }

    @Test
    @DisplayName("Fallback is applied for unresolved and transient failures")
    void shouldApplyFallback_forRecoverableFailures_returnsTrue() {
        assertTrue(resolver.shouldApplyFallback(FailureType.EMPTY_RESPONSE));
        assertTrue(resolver.shouldApplyFallback(FailureType.TIMEOUT));
        assertTrue(resolver.shouldApplyFallback(FailureType.NETWORK_ERROR));
        assertTrue(resolver.shouldApplyFallback(FailureType.RATE_LIMIT));
        assertTrue(resolver.shouldApplyFallback(FailureType.UNKNOWN));
        assertTrue(resolver.shouldApplyFallback(FailureType.TRANSIENT));
    }

    @Test
    @DisplayName("Fallback is not applied for permanent or missing failure types")
    void shouldApplyFallback_forPermanentOrNull_returnsFalse() {
        assertFalse(resolver.shouldApplyFallback(FailureType.PERMANENT));
        assertFalse(resolver.shouldApplyFallback(null));
    }
}
