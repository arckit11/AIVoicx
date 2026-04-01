package com.vnova.contracts.provider;

/**
 * Enumeration of supported LLM vendors.
 */
public enum LLMVendor {
    GEMINI("gemini"),
    OPENAI("openai"),
    LLAMA("llama"),
    OTHER("other"),
    UNKNOWN("unknown");

    private final String identifier;

    LLMVendor(String identifier) {
        this.identifier = identifier;
    }

    public String getIdentifier() {
        return identifier;
    }

    public static LLMVendor fromIdentifier(String identifier) {
        if (identifier == null)
            return UNKNOWN;

        for (LLMVendor vendor : values()) {
            if (vendor.identifier.equalsIgnoreCase(identifier)) {
                return vendor;
            }
        }
        return UNKNOWN;
    }
}
