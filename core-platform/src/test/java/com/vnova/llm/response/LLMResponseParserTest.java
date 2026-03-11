package com.vnova.llm.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LLMResponseParserTest {

    private LLMResponseParser parser;

    @BeforeEach
    void setUp() {
        // We use a real ObjectMapper to test the actual Jackson deserialization
        parser = new LLMResponseParser(new ObjectMapper());
    }

    @Test
    void parse_validJson_returnsConfiguredLLMResponse() {
        // Arrange
        String validJson = """
                {
                    "intent": "purchase",
                    "action": "ADD_TO_CART",
                    "parameters": {
                        "productId": "12345",
                        "quantity": 2
                    },
                    "confidence": 0.95
                }
                """;

        // Act
        LLMResponse response = parser.parse(validJson);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getIntent()).isEqualTo("purchase");
        assertThat(response.getAction()).isEqualTo("ADD_TO_CART");
        assertThat(response.getConfidence()).isEqualTo(0.95);
        assertThat(response.getParameters()).containsEntry("productId", "12345");
        assertThat(response.getParameters()).containsEntry("quantity", 2);
    }

    @Test
    void parse_invalidJson_throwsLLMResponseParsingException() {
        // Arrange
        String invalidJson = "{ \"intent\": \"purchase\", \"action\": \"ADD_TO_CART\" "; // Missing closing brace

        // Act & Assert
        LLMResponseParsingException exception = assertThrows(
                LLMResponseParsingException.class,
                () -> parser.parse(invalidJson));
        assertThat(exception.getMessage()).contains("Failed to parse LLM response JSON");
    }

    @Test
    void parse_nullOrEmptyString_throwsLLMResponseParsingException() {
        // Act & Assert
        assertThrows(LLMResponseParsingException.class, () -> parser.parse(null));
        assertThrows(LLMResponseParsingException.class, () -> parser.parse(""));
        assertThrows(LLMResponseParsingException.class, () -> parser.parse("   "));
    }
}
