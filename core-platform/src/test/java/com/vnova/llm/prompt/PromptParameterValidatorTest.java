package com.vnova.llm.prompt;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class PromptParameterValidatorTest {

    private final PromptParameterValidator validator = new PromptParameterValidator();

    @Test
    void shouldPassWhenAllVariablesArePresent() {
        PromptTemplate template = new PromptTemplate("test-1", "Hello {{name}}, welcome to {{city}}");
        Map<String, String> params = Map.of("name", "Alice", "city", "Paris");

        assertDoesNotThrow(() -> validator.validate(template, params));
    }

    @Test
    void shouldPassWhenTemplateHasNoVariables() {
        PromptTemplate template = new PromptTemplate("test-2", "Just a normal string");

        assertDoesNotThrow(() -> validator.validate(template, Map.of()));
        assertDoesNotThrow(() -> validator.validate(template, null));
    }

    @Test
    void shouldThrowWhenVariableIsMissing() {
        PromptTemplate template = new PromptTemplate("test-3", "Hello {{name}}, welcome to {{city}}");
        Map<String, String> params = Map.of("name", "Bob"); // missing "city"

        MissingPromptParameterException ex = assertThrows(
                MissingPromptParameterException.class,
                () -> validator.validate(template, params));

        assertEquals("Missing prompt variable: city", ex.getMessage());
    }

    @Test
    void shouldThrowWhenParametersAreNullButVariablesExist() {
        PromptTemplate template = new PromptTemplate("test-4", "Value is {{val}}");

        MissingPromptParameterException ex = assertThrows(
                MissingPromptParameterException.class,
                () -> validator.validate(template, null));

        assertEquals("Missing prompt variable: val", ex.getMessage());
    }

    @Test
    void shouldThrowWhenTemplateIsNull() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate(null, Map.of()));
    }
}
