package com.vnova.ai.service;

import com.vnova.ai.client.LLMClient;
import com.vnova.ai.client.LLMResponse;
import com.vnova.llm.prompt.PromptBuilderService;
import com.vnova.llm.prompt.PromptTemplate;
import com.vnova.llm.response.LLMResponseParser;
import com.vnova.llm.response.LLMResponseValidationException;
import com.vnova.llm.response.LLMResponseValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Instant;
import java.util.Map;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PromptExecutionServiceTest {

        @Mock
        private PromptBuilderService promptBuilderService;
        @Mock
        private LLMClient llmClient;

        @Mock
        private LLMResponseParser responseParser;

        @Mock
        private LLMResponseValidator responseValidator;

        @InjectMocks
        private PromptExecutionService service;

        private PromptTemplate mockTemplate;
        private final String EXPECTED_PROMPT_TEXT = "Resolved Prompt Text";

        @BeforeEach
        void setUp() {
                mockTemplate = new PromptTemplate("test-1", "Hello {{name}}");
        }

    @Test
    void executePromptReactive_successfulExecution_returnsValidatedResponse() {
        com.vnova.llm.response.LLMResponse expectedParsedResponse = new com.vnova.llm.response.LLMResponse(
                "search_products", "CATALOG_SEARCH", Map.of("query", "Alice"), 0.95
        );

        LLMResponse mockRawResponse = LLMResponse.builder()
                .content("{\"mock\":\"json\"}")
                .model("test-model")
                .provider("test")
                .timestamp(Instant.now())
                .build();

        when(promptBuilderService.buildPrompt(eq(mockTemplate), anyMap())).thenReturn(EXPECTED_PROMPT_TEXT);
        when(llmClient.invoke(any())).thenReturn(Mono.just(mockRawResponse));
        when(responseParser.parse(anyString())).thenReturn(expectedParsedResponse);
        doNothing().when(responseValidator).validate(expectedParsedResponse);

        StepVerifier.create(service.executePromptReactive(mockTemplate, Map.of("name", "Alice")))
                .assertNext(actualResponse -> assertThat(actualResponse).isNotNull())
                .verifyComplete();

        verify(promptBuilderService).buildPrompt(eq(mockTemplate), anyMap());
        verify(llmClient).invoke(any());
        verify(responseParser).parse("{\"mock\":\"json\"}");
        verify(responseValidator).validate(expectedParsedResponse);
    }

        @Test
        void executePrompt_missingRequiredFields_throwsValidationException() {
                // Arrange
                LLMResponse mockRawResponse = LLMResponse.builder()
                                .content("{\"mock\":\"json\"}")
                                .model("test-model")
                                .provider("test")
                                .build();

                com.vnova.llm.response.LLMResponse invalidParsedResponse = new com.vnova.llm.response.LLMResponse(
                                null, null, Map.of(), 0.0 // Null intent and action
                );

                when(promptBuilderService.buildPrompt(any(), anyMap())).thenReturn(EXPECTED_PROMPT_TEXT);
                when(llmClient.invoke(any())).thenReturn(Mono.just(mockRawResponse));
                when(responseParser.parse(anyString())).thenReturn(invalidParsedResponse);

                // Mock the validator to throw the exception like it would in reality
                doThrow(new LLMResponseValidationException("LLMResponse intent cannot be null or empty"))
                                .when(responseValidator).validate(invalidParsedResponse);

                // Act & Assert
                LLMResponseValidationException exception = assertThrows(
                                LLMResponseValidationException.class,
                                () -> service.executePrompt(mockTemplate, Map.of("name", "Alice")));

                assertThat(exception.getMessage()).contains("LLMResponse intent cannot be null");
                verify(responseValidator).validate(invalidParsedResponse);
        }

        @Test
        void executePrompt_invalidAction_throwsValidationException() {
                // Arrange
                LLMResponse mockRawResponse = LLMResponse.builder()
                                .content("{\"mock\":\"json\"}")
                                .model("test-model")
                                .provider("test")
                                .build();

                // Hallucinated action not in ActionEnum
                com.vnova.llm.response.LLMResponse hallucinatedResponse = new com.vnova.llm.response.LLMResponse(
                                "stealing", "HACK_MAINFRAME", Map.of(), 0.1);

                when(promptBuilderService.buildPrompt(any(), anyMap())).thenReturn(EXPECTED_PROMPT_TEXT);
                when(llmClient.invoke(any())).thenReturn(Mono.just(mockRawResponse));
                when(responseParser.parse(anyString())).thenReturn(hallucinatedResponse);

                doThrow(new LLMResponseValidationException(
                                "Hallucination detected: Action 'HACK_MAINFRAME' does not exist"))
                                .when(responseValidator).validate(hallucinatedResponse);

                // Act & Assert
                LLMResponseValidationException exception = assertThrows(
                                LLMResponseValidationException.class,
                                () -> service.executePrompt(mockTemplate, Map.of("name", "Bob")));

                assertThat(exception.getMessage())
                                .contains("Hallucination detected: Action 'HACK_MAINFRAME' does not exist");
                verify(responseValidator).validate(hallucinatedResponse);
        }
}
