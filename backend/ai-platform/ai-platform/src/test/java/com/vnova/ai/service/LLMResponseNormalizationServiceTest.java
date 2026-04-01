package com.vnova.ai.service;

import com.vnova.contracts.provider.LLMVendor;
import com.vnova.llm.response.LLMResponseAdapter;
import com.vnova.llm.response.NormalizedLLMResponse;
import com.vnova.llm.response.LLMResponseParsingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class LLMResponseNormalizationServiceTest {

    private LLMResponseAdapter mockGeminiAdapter;
    private LLMResponseNormalizationService normalizationService;

    @BeforeEach
    void setUp() {
        mockGeminiAdapter = mock(LLMResponseAdapter.class);

        // Register known adapters into the service
        normalizationService = new LLMResponseNormalizationService(Map.of(
                LLMVendor.GEMINI, mockGeminiAdapter));
    }

    @Test
    void normalize_validVendor_callsConfiguredAdapter() {
        // Arrange
        String rawResponse = "{\"mock\":\"response\"}";
        NormalizedLLMResponse expectedResponse = new NormalizedLLMResponse("test-intent", "test-action", Map.of(), 1.0);

        when(mockGeminiAdapter.adapt(rawResponse)).thenReturn(expectedResponse);

        // Act
        NormalizedLLMResponse actualResponse = normalizationService.normalize(rawResponse, LLMVendor.GEMINI);

        // Assert
        assertThat(actualResponse).isEqualTo(expectedResponse);
        verify(mockGeminiAdapter).adapt(rawResponse);
    }

    @Test
    void normalize_unsupportedVendor_throwsException() {
        // Arrange
        String rawResponse = "{\"mock\":\"response\"}";
        // OPENAI is not in our setUp Map

        // Act & Assert
        LLMResponseParsingException exception = assertThrows(
                LLMResponseParsingException.class,
                () -> normalizationService.normalize(rawResponse, LLMVendor.OPENAI));

        assertThat(exception.getMessage()).contains("Unsupported LLMVendor or missing adapter configuration: OPENAI");
    }

    @Test
    void normalize_nullVendor_throwsException() {
        // Arrange
        String rawResponse = "{\"mock\":\"response\"}";

        // Act & Assert
        LLMResponseParsingException exception = assertThrows(
                LLMResponseParsingException.class,
                () -> normalizationService.normalize(rawResponse, null));

        assertThat(exception.getMessage()).contains("Unsupported LLMVendor");
    }

    @Test
    void normalize_invalidJsonResponse_propagatesException() {
        // Arrange
        String rawResponse = "invalid json";
        when(mockGeminiAdapter.adapt(rawResponse))
                .thenThrow(new LLMResponseParsingException("Failed to decode Gemini JSON response"));

        // Act & Assert
        LLMResponseParsingException exception = assertThrows(
                LLMResponseParsingException.class,
                () -> normalizationService.normalize(rawResponse, LLMVendor.GEMINI));

        assertThat(exception.getMessage()).contains("Failed to decode Gemini JSON");
        verify(mockGeminiAdapter).adapt(rawResponse);
    }

    @Test
    void normalize_missingRequiredFields_propagatesException() {
        // Arrange
        String rawResponse = "{\"missing\":\"fields\"}";
        when(mockGeminiAdapter.adapt(rawResponse))
                .thenThrow(new LLMResponseParsingException("Extracted text from Gemini response is empty"));

        // Act & Assert
        LLMResponseParsingException exception = assertThrows(
                LLMResponseParsingException.class,
                () -> normalizationService.normalize(rawResponse, LLMVendor.GEMINI));

        assertThat(exception.getMessage()).contains("Extracted text from Gemini response is empty");
        verify(mockGeminiAdapter).adapt(rawResponse);
    }
}
