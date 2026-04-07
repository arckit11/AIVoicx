package com.vnova.core.resilience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogger;

class RecoveryManagerTest {

    private final ExecutionStepLogger logger = mock(ExecutionStepLogger.class);
    private final RecoveryManager recoveryManager = new RecoveryManager(logger);

    RecoveryManagerTest() {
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
    @DisplayName("Recover returns a safe fallback response for unresolved failures")
    void recover_forRetryableFailure_returnsSafeFallback() {
        LLMRequest request = new LLMRequest();
        request.setPrompt("help");
        request.setSessionId("session-1");
        request.setTenantId("tenant-1");

        LLMResponse response = recoveryManager.recover(
                "exec-1",
                FailureType.UNKNOWN,
                request,
                new RuntimeException("boom"));

        assertNotNull(response);
        assertEquals("Sorry, I couldn't process that. Please try again.", response.getContent());
        assertEquals("system-fallback", response.getProviderName());
        assertEquals("recovery-default", response.getModel());
        assertEquals("RETURN_SAFE_FALLBACK", response.getMetadata().get("recoveryAction"));
    }

    @Test
    @DisplayName("Recover returns a terminal message for permanent failures")
    void recover_forPermanentFailure_returnsPermanentMessage() {
        LLMRequest request = new LLMRequest();
        request.setPrompt("help");

        LLMResponse response = recoveryManager.recover(
                "exec-2",
                FailureType.PERMANENT,
                request,
                new IllegalArgumentException("bad request"));

        assertNotNull(response);
        assertEquals("Sorry, that request could not be completed.", response.getContent());
        assertEquals("system-fallback", response.getProviderName());
        assertEquals("FAIL_FAST", response.getMetadata().get("recoveryAction"));
    }

    @Test
    @DisplayName("Partial failures are mapped to explicit partial-response recovery")
    void recover_forPartialFailure_returnsPartialResponseAction() {
        LLMRequest request = new LLMRequest();
        request.setPrompt("help");

        LLMResponse response = recoveryManager.recover(
                "exec-3",
                FailureType.EMPTY_RESPONSE,
                request,
                new RuntimeException("partial"));

        assertNotNull(response);
        assertEquals("Partial results are available, but some steps could not be completed.", response.getContent());
        assertEquals("RETURN_PARTIAL_RESPONSE", response.getMetadata().get("recoveryAction"));
        assertEquals("EMPTY_RESPONSE", response.getMetadata().get("failureType"));
    }

    @Test
    @DisplayName("Recovery actions are explicitly defined for partial and terminal failures")
    void determineRecoveryAction_returnsDefinedActions() {
        assertEquals(RecoveryAction.RETURN_PARTIAL_RESPONSE, recoveryManager.determineRecoveryAction(FailureType.EMPTY_RESPONSE));
        assertEquals(RecoveryAction.RETURN_SAFE_FALLBACK, recoveryManager.determineRecoveryAction(FailureType.TIMEOUT));
        assertEquals(RecoveryAction.FAIL_FAST, recoveryManager.determineRecoveryAction(FailureType.PERMANENT));
        assertTrue(recoveryManager.determineRecoveryAction(null) == RecoveryAction.RETURN_SAFE_FALLBACK);
    }
}
