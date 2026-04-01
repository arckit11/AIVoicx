package com.vnova.ai.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.llm.response.LLMResponseAdapter;
import com.vnova.llm.response.NormalizedLLMResponse;
import com.vnova.llm.response.LLMResponseParsingException;

/**
 * Adapter implementation for the Gemini API.
 * Converts the raw Gemini JSON wrapper into a unified NormalizedLLMResponse.
 */
public class GeminiResponseAdapter implements LLMResponseAdapter {

    private final ObjectMapper objectMapper;

    public GeminiResponseAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public NormalizedLLMResponse adapt(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new LLMResponseParsingException("Raw Gemini response is null or empty");
        }

        try {
            JsonNode rootNode = objectMapper.readTree(rawResponse);

            // Navigate through Gemini's response structure:
            // { "candidates": [ { "content": { "parts": [ { "text": "..." } ] } } ] }
            JsonNode candidatesNode = rootNode.path("candidates");
            if (candidatesNode.isMissingNode() || !candidatesNode.isArray() || candidatesNode.isEmpty()) {
                throw new LLMResponseParsingException("Missing or empty 'candidates' array in Gemini response");
            }

            JsonNode firstCandidate = candidatesNode.get(0);
            JsonNode partsNode = firstCandidate.path("content").path("parts");

            if (partsNode.isMissingNode() || !partsNode.isArray() || partsNode.isEmpty()) {
                throw new LLMResponseParsingException("Missing or empty 'parts' array in Gemini response candidate");
            }

            // Extract the generated text which should be our inner structured JSON
            String innerJsonText = partsNode.get(0).path("text").asText();

            if (innerJsonText == null || innerJsonText.isBlank()) {
                throw new LLMResponseParsingException("Extracted text from Gemini response is empty");
            }

            // Handle potential markdown formatting (```json ... ```)
            // returned by the LLM when outputting JSON
            innerJsonText = innerJsonText.trim();
            if (innerJsonText.startsWith("```json")) {
                innerJsonText = innerJsonText.substring(7);
            } else if (innerJsonText.startsWith("```")) {
                innerJsonText = innerJsonText.substring(3);
            }
            if (innerJsonText.endsWith("```")) {
                innerJsonText = innerJsonText.substring(0, innerJsonText.length() - 3);
            }
            innerJsonText = innerJsonText.trim();

            // Deserialize the cleaned inner JSON text directly into the expected DTO
            return objectMapper.readValue(innerJsonText, NormalizedLLMResponse.class);

        } catch (JsonProcessingException e) {
            throw new LLMResponseParsingException("Failed to decode Gemini JSON response into NormalizedLLMResponse",
                    e);
        } catch (LLMResponseParsingException e) {
            throw e;
        } catch (Exception e) {
            throw new LLMResponseParsingException("Unexpected error adapting Gemini response", e);
        }
    }
}
