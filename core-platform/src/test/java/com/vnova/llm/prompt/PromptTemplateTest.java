package com.vnova.llm.prompt;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PromptTemplateTest {

    @Test
    void shouldExtractVariablesSuccessfully() {
        String text = "You are an assistant. User asked: {{user_input}}. Available actions: {{actions}}";
        PromptTemplate template = new PromptTemplate("test-1", text);

        assertEquals("test-1", template.getTemplateId());
        assertEquals(text, template.getTemplateText());
        assertEquals(List.of("user_input", "actions"), template.getVariables());
    }

    @Test
    void shouldHandleNoVariables() {
        String text = "Just a plain string with no variables.";
        PromptTemplate template = new PromptTemplate("test-2", text);

        assertTrue(template.getVariables().isEmpty());
    }

    @Test
    void shouldHandleVariablesWithWhitespace() {
        String text = "Hello {{ name }}! How is {{  city  }}?";
        PromptTemplate template = new PromptTemplate("test-3", text);

        assertEquals(List.of("name", "city"), template.getVariables());
    }

    @Test
    void shouldRejectNullOrEmptyId() {
        assertThrows(IllegalArgumentException.class, () -> new PromptTemplate(null, "text"));
        assertThrows(IllegalArgumentException.class, () -> new PromptTemplate("  ", "text"));
    }

    @Test
    void shouldRejectNullOrEmptyText() {
        assertThrows(IllegalArgumentException.class, () -> new PromptTemplate("id", null));
        assertThrows(IllegalArgumentException.class, () -> new PromptTemplate("id", "  "));
    }
}
