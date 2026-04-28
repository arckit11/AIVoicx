package com.vnova.ai.service;

import com.vnova.ai.client.LLMClient;
import com.vnova.ai.client.LLMRequest;
import com.vnova.ai.client.LLMResponse;
import com.vnova.llm.prompt.PromptBuilderService;
import com.vnova.llm.prompt.PromptTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletionException;
import java.util.Map;
import reactor.core.publisher.Mono;

/**
 * Service responsible for orchestrating prompt preparation and LLM
 * communication.
 */
@Service
public class PromptExecutionService {

    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(PromptExecutionService.class);

    private final PromptBuilderService promptBuilderService;
    private final LLMClient llmClient;
    private final com.vnova.llm.response.LLMResponseParser responseParser;
    private final com.vnova.llm.response.LLMResponseValidator responseValidator;

    public PromptExecutionService(
            PromptBuilderService promptBuilderService,
            LLMClient llmClient,
            com.vnova.llm.response.LLMResponseParser responseParser,
            com.vnova.llm.response.LLMResponseValidator responseValidator) {
        this.promptBuilderService = promptBuilderService;
        this.llmClient = llmClient;
        this.responseParser = responseParser;
        this.responseValidator = responseValidator;
    }

    /**
     * Injects parameters into a PromptTemplate and sends the final prompt to the
     * LLM. Parses and validates the response object before returning.
     *
     * @param template   the prompt template
     * @param parameters the variables to inject
     * @return the structured response from the LLM provider
     */
    public Mono<com.vnova.llm.response.LLMResponse> executePromptReactive(
            PromptTemplate template,
            Map<String, String> parameters
    ) {
        logger.info("Executing prompt for template: {}", template.getTemplateId());

        String finalPrompt;
        try {
            finalPrompt = promptBuilderService.buildPrompt(template, parameters);
        } catch (IllegalArgumentException e) {
            logger.error("Failed to build prompt due to missing parameters", e);
            throw e;
        }

        return llmClient.invoke(LLMRequest.builder()
                        .model("default")
                        .messages(java.util.List.of(new LLMRequest.Message("user", finalPrompt)))
                        .build())
                .map(rawResponse -> {
                    String jsonContent = rawResponse.content();
                    com.vnova.llm.response.LLMResponse parsedResponse = responseParser.parse(jsonContent);
                    responseValidator.validate(parsedResponse);

                    logger.info("Successfully executed and validated prompt. Intent: {}, Action: {}",
                            parsedResponse.getIntent(), parsedResponse.getAction());
                    return parsedResponse;
                })
                .doOnError(com.vnova.ai.error.LLMException.class,
                        e -> logger.error("LLM Provider error during prompt execution: {}", e.getMessage(), e))
                .doOnError(com.vnova.llm.response.LLMResponseParsingException.class,
                        e -> logger.error("Failed to parse the JSON response from the LLM: {}", e.getMessage(), e))
                .doOnError(com.vnova.llm.response.LLMResponseValidationException.class,
                        e -> logger.error("LLM Response failed structural or hallucination validation: {}", e.getMessage(), e));
    }

    public com.vnova.llm.response.LLMResponse executePrompt(PromptTemplate template, Map<String, String> parameters) {
        try {
            return executePromptReactive(template, parameters).toFuture().join();
        } catch (CompletionException ex) {
            if (ex.getCause() instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw ex;
        }
    }
}
