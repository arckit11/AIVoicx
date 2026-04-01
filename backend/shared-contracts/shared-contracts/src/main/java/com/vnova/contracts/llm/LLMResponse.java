package com.vnova.contracts.llm;

import java.util.HashMap;
import java.util.Map;

/**
 * Vendor-agnostic response from a Large Language Model.
 *
 * <p>
 * Designed as a mutable POJO so provider adapters can populate fields
 * incrementally. Remains completely decoupled from any specific LLM vendor.
 * </p>
 *
 * <h3>Fields</h3>
 * <ul>
 * <li><b>content</b> — the generated text output from the model</li>
 * <li><b>model</b> — identifier of the model that produced this response (e.g.
 * "gpt-4o")</li>
 * <li><b>providerName</b> — name of the LLM provider (e.g. "OpenAI",
 * "Anthropic", "Local")</li>
 * <li><b>tokenUsage</b> — breakdown of prompt/completion/total tokens
 * consumed</li>
 * <li><b>latencyMs</b> — round-trip latency of the LLM call in
 * milliseconds</li>
 * <li><b>metadata</b> — extensible map for any extra provider-specific response
 * data</li>
 * </ul>
 *
 * <p>
 * Pure Java — no Spring, no provider-specific annotations.
 * </p>
 *
 * <h3>Example</h3>
 * 
 * <pre>{@code
 * TokenUsage usage = TokenUsage.of(120, 85);
 *
 * LLMResponse response = new LLMResponse();
 * response.setContent("The capital of France is Paris.");
 * response.setModel("gpt-4o");
 * response.setProviderName("OpenAI");
 * response.setTokenUsage(usage);
 * response.setLatencyMs(432L);
 * }</pre>
 */
public class LLMResponse {

    // ── core output ──────────────────────────────────────────────

    /** The generated text output from the model. */
    private String content;

    /** Identifier of the model that produced this response. */
    private String model;

    /** Name of the LLM provider (e.g. "OpenAI", "Anthropic"). */
    private String providerName;

    // ── usage & performance ──────────────────────────────────────

    /** Token consumption breakdown for this call. */
    private TokenUsage tokenUsage;

    /** Round-trip latency of the LLM call in milliseconds. */
    private long latencyMs;

    // ── extensibility ────────────────────────────────────────────

    /** Extensible map for provider-specific response metadata. */
    private Map<String, Object> metadata;

    // ── constructors ─────────────────────────────────────────────

    /**
     * No-arg constructor for frameworks (Jackson, Spring, etc.).
     */
    public LLMResponse() {
        this.content = "";
        this.metadata = new HashMap<>();
    }

    /**
     * Full constructor.
     *
     * @param content      the generated text (null → empty string)
     * @param model        model identifier
     * @param providerName LLM provider name
     * @param tokenUsage   token consumption breakdown (nullable)
     * @param latencyMs    round-trip latency in milliseconds
     * @param metadata     provider-specific metadata (null → empty map)
     */
    public LLMResponse(String content,
            String model,
            String providerName,
            TokenUsage tokenUsage,
            long latencyMs,
            Map<String, Object> metadata) {
        this.content = content != null ? content : "";
        this.model = model;
        this.providerName = providerName;
        this.tokenUsage = tokenUsage;
        this.latencyMs = latencyMs;
        this.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
    }

    // ── static factories ─────────────────────────────────────────

    /**
     * Convenience factory — content and model only, defaults for everything else.
     */
    public static LLMResponse of(String content, String model) {
        return new LLMResponse(content, model, null, null, 0L, null);
    }

    /**
     * Convenience factory with provider name.
     */
    public static LLMResponse of(String content, String model, String providerName) {
        return new LLMResponse(content, model, providerName, null, 0L, null);
    }

    // ── getters & setters ────────────────────────────────────────

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content != null ? content : "";
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public TokenUsage getTokenUsage() {
        return tokenUsage;
    }

    public void setTokenUsage(TokenUsage tokenUsage) {
        this.tokenUsage = tokenUsage;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
    }

    // ── toString ─────────────────────────────────────────────────

    @Override
    public String toString() {
        return "LLMResponse{" +
                "content='" + (content != null && content.length() > 80
                        ? content.substring(0, 80) + "..."
                        : content)
                + '\'' +
                ", model='" + model + '\'' +
                ", providerName='" + providerName + '\'' +
                ", tokenUsage=" + tokenUsage +
                ", latencyMs=" + latencyMs +
                ", metadata=" + metadata +
                '}';
    }

    // ── inner class ──────────────────────────────────────────────

    /**
     * Token usage breakdown for a single LLM call.
     *
     * <ul>
     * <li><b>promptTokens</b> — number of tokens in the input prompt</li>
     * <li><b>completionTokens</b> — number of tokens in the generated response</li>
     * <li><b>totalTokens</b> — total tokens consumed (prompt + completion)</li>
     * </ul>
     */
    public static class TokenUsage {

        private int promptTokens;
        private int completionTokens;
        private int totalTokens;

        public TokenUsage() {
        }

        public TokenUsage(int promptTokens, int completionTokens, int totalTokens) {
            this.promptTokens = promptTokens;
            this.completionTokens = completionTokens;
            this.totalTokens = totalTokens;
        }

        /**
         * Convenience factory that auto-calculates totalTokens.
         */
        public static TokenUsage of(int promptTokens, int completionTokens) {
            return new TokenUsage(promptTokens, completionTokens, promptTokens + completionTokens);
        }

        public int getPromptTokens() {
            return promptTokens;
        }

        public void setPromptTokens(int promptTokens) {
            this.promptTokens = promptTokens;
        }

        public int getCompletionTokens() {
            return completionTokens;
        }

        public void setCompletionTokens(int completionTokens) {
            this.completionTokens = completionTokens;
        }

        public int getTotalTokens() {
            return totalTokens;
        }

        public void setTotalTokens(int totalTokens) {
            this.totalTokens = totalTokens;
        }

        @Override
        public String toString() {
            return "TokenUsage{" +
                    "promptTokens=" + promptTokens +
                    ", completionTokens=" + completionTokens +
                    ", totalTokens=" + totalTokens +
                    '}';
        }
    }
}
