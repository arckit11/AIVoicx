package com.vnova.ai.service;

import com.vnova.ai.client.LLMClient;
import com.vnova.ai.client.LLMResponse;
import com.vnova.llm.prompt.PromptBuilderService;
import com.vnova.llm.prompt.PromptTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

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
    public com.vnova.llm.response.LLMResponse executePrompt(PromptTemplate template, Map<String, String> parameters) {
        logger.info("Executing prompt for template: {}", template.getTemplateId());

        String finalPrompt;
        try {
            finalPrompt = promptBuilderService.buildPrompt(template, parameters);
        } catch (IllegalArgumentException e) {
            logger.error("Failed to build prompt due to missing parameters", e);
            throw e;
        }

        try {
            // Send prompt via LLM provider adapter
            LLMResponse rawResponse = llmClient.sendPrompt(finalPrompt);

            // The content field typically holds the raw JSON string text from the LLM
            String jsonContent = rawResponse.content();

            // Parse response into structured object
            com.vnova.llm.response.LLMResponse parsedResponse = responseParser.parse(jsonContent);

            // Validate against hallucinations or missing required schema
            responseValidator.validate(parsedResponse);

            logger.info("Successfully executed and validated prompt. Intent: {}, Action: {}",
                    parsedResponse.getIntent(), parsedResponse.getAction());

            return parsedResponse;

        } catch (com.vnova.ai.error.LLMException e) {
            // This catches LLMTimeoutException, LLMProviderException, etc directly from the
            // client.
            logger.error("LLM Provider error during prompt execution: {}", e.getMessage(), e);
            throw e;
        } catch (com.vnova.llm.response.LLMResponseParsingException e) {
            logger.error("Failed to parse the JSON response from the LLM: {}", e.getMessage(), e);
            throw e;
        } catch (com.vnova.llm.response.LLMResponseValidationException e) {
            logger.error("LLM Response failed structural or hallucination validation: {}", e.getMessage(), e);
            throw e;
        }
    }
}
