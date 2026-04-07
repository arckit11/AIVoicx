package com.vnova.llm.prompt;

/**
 * Exception thrown when a requested prompt template is not found in the
 * registry.
 */
public class PromptTemplateNotFoundException extends RuntimeException {

    public PromptTemplateNotFoundException(String templateId) {
        super(String.format("Prompt template not found for ID: '%s'", templateId));
    }
}
