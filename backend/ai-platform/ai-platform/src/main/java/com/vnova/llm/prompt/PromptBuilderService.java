package com.vnova.llm.prompt;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PromptBuilderService {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{([^}]+)\\}\\}");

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
            String variableName = matcher.group(1).trim();
            if (parameters == null || !parameters.containsKey(variableName)) {
                throw new IllegalArgumentException("Missing required parameter for prompt template: " + variableName);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(parameters.get(variableName)));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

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
        params.put("available_actions", String.join(", ", context.getAvailableActions()));
        return params;
    }
}
