package com.vnova.core.llm;

import com.vnova.core.llm.internal.DefaultLLMService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMException;
import com.vnova.contracts.llm.LLMProvider;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;

@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultLLMService")
class DefaultLLMServiceTest {

    @Mock
    private LLMAdapter adapter;

    private DefaultLLMService service;

    @BeforeEach
    void setUp() {
        when(adapter.getProvider()).thenReturn(LLMProvider.GEMINI);
        service = new DefaultLLMService(adapter);
    }

    // ── happy path ──────────────────────────────────────────────

    @Test
    @DisplayName("generate() delegates to adapter and returns its response")
    void generate_delegatesToAdapter() {
        LLMRequest request = LLMRequest.of("What is 2 + 2?");
        LLMResponse expected = LLMResponse.of("4", "gpt-4o");
        when(adapter.generate(request)).thenReturn(expected);

        LLMResponse actual = service.generate(request);

        assertSame(expected, actual);
        verify(adapter).generate(request);
    }

    // ── input validation ────────────────────────────────────────

    @Test
    @DisplayName("generate() throws IllegalArgumentException for null request")
    void generate_nullRequest_throwsException() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.generate(null));

        assertEquals("LLMRequest must not be null", ex.getMessage());
        verifyNoInteractions(adapter);
    }

    @Test
    @DisplayName("generate() throws IllegalArgumentException when prompt is null")
    void generate_nullPrompt_throwsException() {
        LLMRequest request = new LLMRequest();
        // prompt defaults to null in the no-arg constructor

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.generate(request));

        assertEquals("LLMRequest prompt must not be null", ex.getMessage());
        verifyNoInteractions(adapter);
    }

    // ── error handling ──────────────────────────────────────────

    @Test
    @DisplayName("generate() propagates LLMException from adapter unchanged")
    void generate_adapterThrowsLLMException_propagates() {
        LLMRequest request = LLMRequest.of("Hello");
        LLMException expected = new LLMException(
                LLMException.ErrorCode.LLM_TIMEOUT,
                "Provider timed out");
        when(adapter.generate(request)).thenThrow(expected);

        LLMException actual = assertThrows(
                LLMException.class,
                () -> service.generate(request));

        assertSame(expected, actual);
        assertEquals(LLMException.ErrorCode.LLM_TIMEOUT, actual.getErrorCode());
    }

    @Test
    @DisplayName("generate() wraps unexpected RuntimeException in LLMException(LLM_UNKNOWN_ERROR)")
    void generate_adapterThrowsRuntimeException_wrapsInLLMException() {
        LLMRequest request = LLMRequest.of("Hello");
        RuntimeException cause = new RuntimeException("connection refused");
        when(adapter.generate(request)).thenThrow(cause);

        LLMException actual = assertThrows(
                LLMException.class,
                () -> service.generate(request));

        assertEquals(LLMException.ErrorCode.LLM_UNKNOWN_ERROR, actual.getErrorCode());
        assertNotNull(actual.getCause());
        assertSame(cause, actual.getCause());
    }
}
