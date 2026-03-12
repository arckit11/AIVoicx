package com.vnova.llm.prompt;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderServiceTest {

    private final PromptBuilderService builderService = new PromptBuilderService();

    @Test
    void shouldReplaceVariablesCorrectly() {
        PromptTemplate template = new PromptTemplate("test-1", "User asked: {{user_input}}");

        String result = builderService.buildPrompt(template, Map.of("user_input", "show sneakers under 3000"));

        assertEquals("User asked: show sneakers under 3000", result);
    }

    @Test
    void shouldHandleMultipleVariablesAndPreserveWhitespace() {
        PromptTemplate template = new PromptTemplate(
                "test-2",
                "Hello {{ name }},\n\nYour order {{ orderId }} is confirmed.");

        String result = builderService.buildPrompt(template, Map.of(
                "name", "Alice",
                "orderId", "12345"));

        assertEquals("Hello Alice,\n\nYour order 12345 is confirmed.", result);
    }

    @Test
    void shouldThrowExceptionForMissingVariable() {
        PromptTemplate template = new PromptTemplate("test-3", "Hello {{name}}, welcome to {{city}}!");

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> builderService.buildPrompt(template, Map.of("name", "Bob")));

        assertTrue(ex.getMessage().contains("city"),
                "Exception message should mention the missing variable: " + ex.getMessage());
    }

    @Test
    void shouldEscapeRegexCharactersInReplacementValue() {
        PromptTemplate template = new PromptTemplate("test-4", "Price: {{price}}");

        // Literal dollar signs and backslashes can blow up `appendReplacement` if not
        // quoted
        String result = builderService.buildPrompt(template, Map.of("price", "$100 \\ 50"));

        assertEquals("Price: $100 \\ 50", result);
    }

    @Test
    void shouldBuildContextParametersCorrectly() {
        PromptContext context = new PromptContext("S-101", "demo_store", "User: Hi",
                List.of("SEARCH_PRODUCT", "CART_ADD"));

        Map<String, String> params = builderService.buildContextParameters(context);

        assertEquals("S-101", params.get("session_id"));
        assertEquals("demo_store", params.get("tenant_id"));
        assertEquals("User: Hi", params.get("conversation_history"));
        assertEquals("SEARCH_PRODUCT, CART_ADD", params.get("available_actions"));
    }

    @Test
    void shouldHandleEmptyContextInBuildContextParameters() {
        PromptContext context = new PromptContext(null, null, null, null);
        Map<String, String> params = builderService.buildContextParameters(context);

        assertNull(params.get("session_id"));
        assertNull(params.get("tenant_id"));
        assertEquals("", params.get("conversation_history"));
        assertEquals("", params.get("available_actions"));
    }
}
