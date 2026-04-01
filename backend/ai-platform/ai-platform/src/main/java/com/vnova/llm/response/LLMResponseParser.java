package com.vnova.llm.response;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class LLMResponseParser {

    private final ObjectMapper objectMapper;

    public LLMResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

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
