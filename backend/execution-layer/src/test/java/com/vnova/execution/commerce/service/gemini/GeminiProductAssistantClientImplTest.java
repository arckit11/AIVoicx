package com.vnova.execution.commerce.service.gemini;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

class GeminiProductAssistantClientImplTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private GeminiProductAssistantClientImpl client;

    @BeforeEach
    void setUp() {
        client = new GeminiProductAssistantClientImpl(
                WebClient.builder(),
                objectMapper,
                "https://generativelanguage.googleapis.com",
                "test-api-key",
                "gemini-2.5-flash",
                1024,
                0.1,
                30000);
    }

    @Test
    void extractFunctionCallResult_findsFunctionCallOutsideFirstPart() throws Exception {
        JsonNode response = objectMapper.readTree("""
                {
                  "responseId": "resp-1",
                  "modelVersion": "gemini-2.5-flash",
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          { "text": "Thinking..." },
                          {
                            "functionCall": {
                              "id": "call-1",
                              "name": "search_products",
                              "args": {
                                "query": "headphones",
                                "limit": 3
                              }
                            }
                          }
                        ]
                      }
                    }
                  ]
                }
                """);

        GeminiFunctionCallResult result = client.extractFunctionCallResult(response);

        assertEquals("search_products", result.functionCall().name());
        assertEquals("headphones", result.functionCall().arguments().path("query").asText());
        assertEquals("resp-1", result.responseId());
    }

    @Test
    void extractAssistantReply_combinesTextAcrossCandidates() throws Exception {
        JsonNode response = objectMapper.readTree("""
                {
                  "responseId": "resp-2",
                  "modelVersion": "gemini-2.5-flash",
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          { "functionCall": { "name": "search_products", "args": { "query": "headphones" } } }
                        ]
                      }
                    },
                    {
                      "content": {
                        "parts": [
                          { "text": "I found a few great headphones for you." }
                        ]
                      }
                    }
                  ]
                }
                """);

        GeminiAssistantReply reply = client.extractAssistantReply(response);

        assertEquals("I found a few great headphones for you.", reply.text());
        assertEquals("resp-2", reply.responseId());
    }

    @Test
    void extractFunctionCallResult_throwsWhenNoContentPartsExist() throws Exception {
        JsonNode response = objectMapper.readTree("""
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": []
                      }
                    }
                  ]
                }
                """);

        assertThrows(IllegalStateException.class, () -> client.extractFunctionCallResult(response));
    }
}
