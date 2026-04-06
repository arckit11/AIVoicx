package com.vnova.llm.prompt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Represents a reusable prompt template with placeholders.
 * Placeholders are defined using double curly braces, e.g., {{variable_name}}.
 */
public class PromptTemplate {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{([^}]+)\\}\\}");

    private final String templateId;
    private final String templateText;
    private final List<String> variables;

    /**
     * Creates a new PromptTemplate and automatically extracts variables from the
     * text.
     *
     * @param templateId   A unique identifier for this template
     * @param templateText The prompt text containing placeholders
     */
    public PromptTemplate(String templateId, String templateText) {
        this(templateId, templateText, extractVariables(templateText));
    }

    /**
     * Creates a new PromptTemplate with explicitly provided variables.
     *
     * @param templateId   A unique identifier for this template
     * @param templateText The prompt text containing placeholders
     * @param variables    The list of expected variables
     */
    public PromptTemplate(String templateId, String templateText, List<String> variables) {
        if (templateId == null || templateId.trim().isEmpty()) {
            throw new IllegalArgumentException("templateId must not be null or empty");
        }
        if (templateText == null || templateText.trim().isEmpty()) {
            throw new IllegalArgumentException("templateText must not be null or empty");
        }
        this.templateId = templateId;
        this.templateText = templateText;
        this.variables = variables != null ? List.copyOf(variables) : Collections.emptyList();
    }

    private static List<String> extractVariables(String text) {
        if (text == null) {
            return Collections.emptyList();
        }
        List<String> vars = new ArrayList<>();
        Matcher matcher = VARIABLE_PATTERN.matcher(text);
        while (matcher.find()) {
            vars.add(matcher.group(1).trim());
        }
        return Collections.unmodifiableList(vars);
    }

    public String getTemplateId() {
        return templateId;
    }

    public String getTemplateText() {
        return templateText;
    }

    public List<String> getVariables() {
        return variables;
    }
}
