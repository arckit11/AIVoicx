package com.vnova.llm.response;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/**
 * Parses raw JSON strings returned from the LLM into structured
 * {@link LLMResponse} objects using Jackson.
 */
@Component
public class LLMResponseParser {

    private final ObjectMapper objectMapper;

    /**
     * Constructs the parser with an explicitly provided ObjectMapper.
     *
     * @param objectMapper the Jackson ObjectMapper
     */
    public LLMResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Parses the given JSON string into an LLMResponse object.
     *
     * @param jsonResponse the raw JSON string from the LLM
     * @return the structured LLMResponse object
     * @throws LLMResponseParsingException if parsing fails
     */
    public LLMResponse parse(String jsonResponse) {
        if (jsonResponse == null || jsonResponse.isBlank()) {
            throw new LLMResponseParsingException("JSON response cannot be null or empty");
        }

        try {
            return objectMapper.readValue(jsonResponse, LLMResponse.class);
        } catch (JsonProcessingException e) {
            throw new LLMResponseParsingException("Failed to parse LLM response JSON into LLMResponse object", e);
        }
    }
}
