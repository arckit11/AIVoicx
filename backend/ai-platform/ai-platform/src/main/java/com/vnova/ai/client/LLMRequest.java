package com.vnova.ai.client;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider-agnostic request payload for LLM invocations.
 *
 * <p>
 * Encapsulates everything the platform needs to send to any LLM provider,
 * regardless of vendor-specific wire formats.
 * </p>
 *
 * @since 1.0.0
 */
public final class LLMRequest {

    private final String model;
    private final List<Message> messages;
    private final Map<String, Object> parameters;
    private final String requestId;

    private LLMRequest(Builder builder) {
        this.model = Objects.requireNonNull(builder.model, "model must not be null");
        this.messages = List.copyOf(Objects.requireNonNull(builder.messages, "messages must not be null"));
        this.parameters = builder.parameters == null ? Map.of() : Map.copyOf(builder.parameters);
        this.requestId = builder.requestId;
    }

    public String model() {
        return model;
    }

    public List<Message> messages() {
        return messages;
    }

    public Map<String, Object> parameters() {
        return parameters;
    }

    public String requestId() {
        return requestId;
    }

    /**
     * A single message in the conversation (role + content).
     */
    public record Message(String role, String content) {
        public Message {
            Objects.requireNonNull(role, "role must not be null");
            Objects.requireNonNull(content, "content must not be null");
        }
    }

    // ── Builder ─────────────────────────────────────────────────

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String model;
        private List<Message> messages;
        private Map<String, Object> parameters;
        private String requestId;

        private Builder() {
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder messages(List<Message> messages) {
            this.messages = messages;
            return this;
        }

        public Builder parameters(Map<String, Object> parameters) {
            this.parameters = parameters;
            return this;
        }

        public Builder requestId(String requestId) {
            this.requestId = requestId;
            return this;
        }

        public LLMRequest build() {
            return new LLMRequest(this);
        }
    }
}
