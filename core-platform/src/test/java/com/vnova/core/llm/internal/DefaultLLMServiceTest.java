package com.vnova.core.llm.internal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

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

/**
 * Unit tests for {@link DefaultLLMService}.
 * Focuses on synchronous vs asynchronous execution and timeout protection.
 */
@ExtendWith(MockitoExtension.class)
class DefaultLLMServiceTest {

    @Mock
    private LLMAdapter mockAdapter;

    private DefaultLLMService llmService;

    @BeforeEach
    void setUp() {
        // The service needs the adapter to return a provider for
        // logging/standardization
        lenient().when(mockAdapter.getProvider()).thenReturn(LLMProvider.OPENAI);
        llmService = new DefaultLLMService(mockAdapter);
    }

    @Test
    @DisplayName("Synchronous request returns standardized response")
    void testSyncRequestReturnsResponse() {
        // Arrange
        LLMRequest request = LLMRequest.of("Hello sync");
        LLMResponse mockResponse = new LLMResponse();
        mockResponse.setContent("Sync response");
        mockResponse.setTokenUsage(LLMResponse.TokenUsage.of(10, 20));

        when(mockAdapter.generate(request)).thenReturn(mockResponse);

        // Act
        LLMResponse actualResponse = llmService.generate(request);

        // Assert
        assertNotNull(actualResponse);
        assertEquals("Sync response", actualResponse.getContent());
        assertEquals("OPENAI", actualResponse.getProviderName());
        assertEquals(30, actualResponse.getTokenUsage().getTotalTokens());
        assertTrue(actualResponse.getLatencyMs() >= 0);

        verify(mockAdapter, times(1)).generate(request);
        verify(mockAdapter, never()).generateAsync(any());
    }

    @Test
    @DisplayName("Asynchronous request returns a Future containing the response")
    void testAsyncRequestReturnsFutureResponse() throws Exception {
        // Arrange
        LLMRequest request = LLMRequest.of("Hello async");
        LLMResponse mockResponse = new LLMResponse();
        mockResponse.setContent("Async response");

        // Mock the adapter returning a completed future
        when(mockAdapter.generateAsync(request))
                .thenReturn(CompletableFuture.completedFuture(mockResponse));

        // Act
        CompletableFuture<LLMResponse> future = llmService.generateAsync(request);
        LLMResponse actualResponse = future.get(1, TimeUnit.SECONDS);

        // Assert
        assertNotNull(actualResponse);
        assertEquals("Async response", actualResponse.getContent());
        assertEquals("OPENAI", actualResponse.getProviderName()); // Formatter applied
        assertNotNull(actualResponse.getTokenUsage()); // Formatter applied (default zeros)

        verify(mockAdapter, times(1)).generateAsync(request);
        verify(mockAdapter, never()).generate(any());
    }

    @Test
    @DisplayName("Asynchronous wrapper handles timeouts gracefully")
    void testAsyncTimeoutHandledProperly() {
        // Arrange
        LLMRequest request = LLMRequest.of("Hello timeout");

        // Create a future that will NEVER complete normally to simulate a stalled API
        CompletableFuture<LLMResponse> stalledFuture = new CompletableFuture<>();
        when(mockAdapter.generateAsync(request)).thenReturn(stalledFuture);

        // Act
        CompletableFuture<LLMResponse> future = llmService.generateAsync(request);

        // Assert
        ExecutionException exception = assertThrows(
                ExecutionException.class,
                () -> future.get(6, TimeUnit.SECONDS),
                "Expected the service layer's 5s timeout to trigger, terminating the future");

        // Verify the exception is our standardized LLMException pointing to a timeout
        Throwable cause = exception.getCause();
        assertInstanceOf(LLMException.class, cause);

        LLMException llmEx = (LLMException) cause;
        assertEquals(LLMException.ErrorCode.LLM_TIMEOUT, llmEx.getErrorCode());
        assertInstanceOf(TimeoutException.class, llmEx.getCause(),
                "Root cause should be java.util.concurrent.TimeoutException");
    }
}
