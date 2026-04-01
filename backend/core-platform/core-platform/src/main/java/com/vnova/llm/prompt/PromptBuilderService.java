package com.vnova.llm.prompt;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service responsible for injecting runtime parameters into a
 * {@link PromptTemplate}.
 */
public class PromptBuilderService {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{([^}]+)\\}\\}");

    /**
     * Replaces placeholders in the template with values from the parameters map.
     *
     * @param template   The prompt template to process
     * @param parameters A map of variable names to their string values
     * @return The fully resolved prompt string ready for the LLM
     * @throws IllegalArgumentException if a required variable from the template is
     *                                  missing in the map
     */
    public String buildPrompt(PromptTemplate template, Map<String, String> parameters) {
        if (template == null) {
            throw new IllegalArgumentException("template cannot be null");
        }
        if (parameters == null && !template.getVariables().isEmpty()) {
            throw new IllegalArgumentException("parameters cannot be null when template requires variables");
        }

        String result = template.getTemplateText();
        Matcher matcher = VARIABLE_PATTERN.matcher(result);
        StringBuilder sb = new StringBuilder();

        while (matcher.find()) {
            String rawVariable = matcher.group(1);
            String variableName = rawVariable.trim();

            if (parameters == null || !parameters.containsKey(variableName)) {
                throw new IllegalArgumentException("Missing required parameter for prompt template: " + variableName);
            }

            String value = parameters.get(variableName);
            // Use Matcher.quoteReplacement to safely replace without interpreting '$' or
            // '\' in the value
            matcher.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(sb);

        return sb.toString();
    }

    /**
     * Converts a {@link PromptContext} into a map of standard parameters that can
     * be injected into a template.
     * Maps fields to common keys such as 'session_id', 'tenant_id',
     * 'conversation_history', and 'available_actions'.
     *
     * @param context The prompt context containing system state
     * @return A map of string key-value pairs representing the context
     */
    public Map<String, String> buildContextParameters(PromptContext context) {
        if (context == null) {
            return Map.of();
        }

        Map<String, String> params = new HashMap<>();
        if (context.getSessionId() != null) {
            params.put("session_id", context.getSessionId());
        }
        if (context.getTenantId() != null) {
            params.put("tenant_id", context.getTenantId());
        }
        params.put("conversation_history", context.getConversationHistory());

        if (!context.getAvailableActions().isEmpty()) {
            params.put("available_actions", String.join(", ", context.getAvailableActions()));
        } else {
            params.put("available_actions", "");
        }

        return params;
    }
}
