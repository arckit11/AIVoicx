package com.vnova.ai.client;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Provider-agnostic response returned by every {@link LLMClient}
 * implementation.
 *
 * <p>
 * Contains the generated content along with provider metadata useful for
 * observability, billing, and diagnostics.
 * </p>
 *
 * @since 1.0.0
 */
public final class LLMResponse {

    private final String content;
    private final String model;
    private final String provider;
    private final String requestId;
    private final TokenUsage tokenUsage;
    private final Instant timestamp;
    private final Map<String, Object> metadata;

    private LLMResponse(Builder builder) {
        this.content = Objects.requireNonNull(builder.content, "content must not be null");
        this.model = builder.model;
        this.provider = builder.provider;
        this.requestId = builder.requestId;
        this.tokenUsage = builder.tokenUsage;
        this.timestamp = builder.timestamp != null ? builder.timestamp : Instant.now();
        this.metadata = builder.metadata == null ? Map.of() : Map.copyOf(builder.metadata);
    }

    public String content() {
        return content;
    }

    public String model() {
        return model;
    }

    public String provider() {
        return provider;
    }

    public String requestId() {
        return requestId;
    }

    public TokenUsage tokenUsage() {
        return tokenUsage;
    }

    public Instant timestamp() {
        return timestamp;
    }

    public Map<String, Object> metadata() {
        return metadata;
    }

    /**
     * Token usage statistics returned by the provider.
     */
    public record TokenUsage(int promptTokens, int completionTokens) {
        public int totalTokens() {
            return promptTokens + completionTokens;
        }
    }

    // ── Builder ─────────────────────────────────────────────────

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String content;
        private String model;
        private String provider;
        private String requestId;
        private TokenUsage tokenUsage;
        private Instant timestamp;
        private Map<String, Object> metadata;

        private Builder() {
        }

        public Builder content(String content) {
            this.content = content;
            return this;
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder provider(String provider) {
            this.provider = provider;
            return this;
        }

        public Builder requestId(String requestId) {
            this.requestId = requestId;
            return this;
        }

        public Builder tokenUsage(TokenUsage tokenUsage) {
            this.tokenUsage = tokenUsage;
            return this;
        }

        public Builder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder metadata(Map<String, Object> meta) {
            this.metadata = meta;
            return this;
        }

        public LLMResponse build() {
            return new LLMResponse(this);
        }
    }
}
