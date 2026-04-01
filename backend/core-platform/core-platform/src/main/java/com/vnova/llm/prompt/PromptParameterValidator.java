package com.vnova.llm.prompt;

import java.util.Map;

/**
 * Validates that all required variables defined in a {@link PromptTemplate}
 * are provided in the runtime parameters map.
 */
public class PromptParameterValidator {

    /**
     * Validates that all expected variables are present in the given parameters
     * map.
     *
     * @param template   The prompt template defining the required variables
     * @param parameters The runtime parameters provided
     * @throws MissingPromptParameterException if any required variable is missing
     * @throws IllegalArgumentException        if the template is null
     */
    public void validate(PromptTemplate template, Map<String, String> parameters) {
        if (template == null) {
            throw new IllegalArgumentException("PromptTemplate cannot be null");
        }

        // If there are variables but parameters is null, fail immediately
        if (!template.getVariables().isEmpty() && parameters == null) {
            // we grab the first missing one to throw the exception cleanly
            throw new MissingPromptParameterException(template.getVariables().get(0));
        }

        for (String variable : template.getVariables()) {
            if (parameters == null || !parameters.containsKey(variable)) {
                throw new MissingPromptParameterException(variable);
            }
        }
    }
}
