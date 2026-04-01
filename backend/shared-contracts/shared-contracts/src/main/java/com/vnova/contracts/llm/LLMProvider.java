package com.vnova.contracts.llm;

/**
 * Supported LLM providers in the VNova AI platform.
 *
 * <p>
 * Used by adapter factories to resolve the correct {@link LLMService}
 * implementation at runtime. For example:
 * </p>
 *
 * <pre>{@code
 * // In an adapter factory
 * public LLMService create(LLMProvider provider) {
 *     return switch (provider) {
 *         case GEMINI -> new GeminiLLMService(config);
 *         case OPENAI -> new OpenAiLLMService(config);
 *         case LOCAL_MODEL -> new LocalModelLLMService(config);
 *     };
 * }
 * }</pre>
 *
 * <p>
 * Adding a new provider is a two-step process:
 * </p>
 * <ol>
 * <li>Add a constant to this enum</li>
 * <li>Create an {@link LLMService} implementation for it</li>
 * </ol>
 */
public enum LLMProvider {

    /** Google Gemini (Vertex AI / AI Studio). */
    GEMINI("gemini"),

    /** OpenAI (GPT-4o, GPT-4, etc.). */
    OPENAI("openai"),

    /** Locally hosted or self-managed model (Ollama, vLLM, etc.). */
    LOCAL_MODEL("local");

    /** Lowercase identifier used in configuration files and API payloads. */
    private final String id;

    LLMProvider(String id) {
        this.id = id;
    }

    /**
     * Returns the lowercase identifier (e.g. for matching config values).
     */
    public String getId() {
        return id;
    }

    /**
     * Resolves an {@code LLMProvider} from a case-insensitive string.
     *
     * @param value the provider name or id
     * @return the matching provider
     * @throws IllegalArgumentException if no match is found
     */
    public static LLMProvider fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Provider value must not be null or blank");
        }
        String normalized = value.trim().toUpperCase().replace("-", "_");
        for (LLMProvider provider : values()) {
            if (provider.name().equals(normalized) || provider.id.equalsIgnoreCase(value.trim())) {
                return provider;
            }
        }
        throw new IllegalArgumentException("Unknown LLM provider: " + value);
    }
}
