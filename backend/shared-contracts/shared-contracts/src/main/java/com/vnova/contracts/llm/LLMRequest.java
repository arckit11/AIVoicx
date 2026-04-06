package com.vnova.contracts.llm;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Vendor-agnostic request to a Large Language Model.
 *
 * <p>
 * Designed as a mutable POJO so that request parameters can be
 * built incrementally. Any LLM provider adapter can read this object
 * and map it to its own API format.
 * </p>
 *
 * <h3>Fields</h3>
 * <ul>
 * <li><b>prompt</b> — the main user instruction or query sent to the model
 * (required)</li>
 * <li><b>systemMessage</b> — optional system-level context that shapes model
 * behaviour</li>
 * <li><b>sessionId</b> — correlates this request with a conversation
 * session</li>
 * <li><b>tenantId</b> — identifies the tenant for multi-tenant
 * environments</li>
 * <li><b>maxTokens</b> — caps the length of the generated response</li>
 * <li><b>temperature</b> — controls randomness (0.0 = deterministic, higher =
 * creative)</li>
 * <li><b>parameters</b> — extensible map for provider-specific knobs (top_p,
 * stop sequences, etc.)</li>
 * </ul>
 *
 * <p>
 * Pure Java — no Spring, no provider-specific annotations.
 * </p>
 */
public class LLMRequest {

    /** Default maximum tokens when not specified. */
    private static final int DEFAULT_MAX_TOKENS = 1024;

    /** Default sampling temperature when not specified. */
    private static final double DEFAULT_TEMPERATURE = 0.7;

    // ── core fields ──────────────────────────────────────────────

    /** The main prompt or instruction sent to the model (required). */
    private String prompt;

    /** Optional system-level context that shapes model behaviour. */
    private String systemMessage;

    // ── session / tenant context ─────────────────────────────────

    /** Correlates this request with a conversation session. */
    private String sessionId;

    /** Identifies the tenant in a multi-tenant environment. */
    private String tenantId;

    // ── generation parameters ────────────────────────────────────

    /** Maximum number of tokens in the generated response. */
    private int maxTokens;

    /** Sampling temperature (0.0–2.0). */
    private double temperature;

    /** Extensible map for provider-specific parameters (top_p, stop, etc.). */
    private Map<String, Object> parameters;

    /**
     * Seed for deterministic generation (null = random, non-null = deterministic).
     */
    private Long seed;

    /** Flag to enable deterministic mode using the seed. */
    private boolean deterministic = false;

    // ── constructors ─────────────────────────────────────────────

    /**
     * No-arg constructor for frameworks (Jackson, Spring, etc.).
     * Sets sensible defaults for maxTokens, temperature, and parameters.
     */
    public LLMRequest() {
        this.maxTokens = DEFAULT_MAX_TOKENS;
        this.temperature = DEFAULT_TEMPERATURE;
        this.parameters = new HashMap<>();
    }

    /**
     * Full constructor.
     *
     * @param prompt        the main prompt (must not be null)
     * @param systemMessage optional system-level context
     * @param sessionId     the session identifier
     * @param tenantId      the tenant identifier
     * @param maxTokens     max tokens for the response (&le; 0 falls back to
     *                      default)
     * @param temperature   sampling temperature (&lt; 0 falls back to default)
     * @param parameters    provider-specific parameters (null → empty map)
     */
    public LLMRequest(String prompt,
            String systemMessage,
            String sessionId,
            String tenantId,
            int maxTokens,
            double temperature,
            Map<String, Object> parameters) {
        this.prompt = Objects.requireNonNull(prompt, "prompt must not be null");
        this.systemMessage = systemMessage;
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.maxTokens = maxTokens > 0 ? maxTokens : DEFAULT_MAX_TOKENS;
        this.temperature = temperature >= 0.0 ? temperature : DEFAULT_TEMPERATURE;
        this.parameters = parameters != null ? new HashMap<>(parameters) : new HashMap<>();
    }

    // ── deterministic execution methods ──────────────────────────

    /**
     * Sets this request to use deterministic generation with a specific seed.
     * 
     * @param seed the random seed for deterministic output
     * @return this request for chaining
     */
    public LLMRequest withDeterministicSeed(long seed) {
        this.seed = seed;
        this.deterministic = true;
        return this;
    }

    /**
     * Enables deterministic mode if the seed is provided.
     * 
     * @param seed optional seed for deterministic generation
     * @return this request for chaining
     */
    public LLMRequest withOptionalSeed(Long seed) {
        this.seed = seed;
        this.deterministic = seed != null;
        return this;
    }

    // ── static factories ─────────────────────────────────────────

    /**
     * Convenience factory — prompt only, all other fields use defaults.
     */
    public static LLMRequest of(String prompt) {
        return new LLMRequest(prompt, null, null, null,
                DEFAULT_MAX_TOKENS, DEFAULT_TEMPERATURE, null);
    }

    /**
     * Convenience factory — prompt + system message, defaults for everything else.
     */
    public static LLMRequest of(String prompt, String systemMessage) {
        return new LLMRequest(prompt, systemMessage, null, null,
                DEFAULT_MAX_TOKENS, DEFAULT_TEMPERATURE, null);
    }

    // ── getters & setters ────────────────────────────────────────

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = Objects.requireNonNull(prompt, "prompt must not be null");
    }

    public String getSystemMessage() {
        return systemMessage;
    }

    public void setSystemMessage(String systemMessage) {
        this.systemMessage = systemMessage;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens > 0 ? maxTokens : DEFAULT_MAX_TOKENS;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature >= 0.0 ? temperature : DEFAULT_TEMPERATURE;
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, Object> parameters) {
        this.parameters = parameters != null ? new HashMap<>(parameters) : new HashMap<>();
    }

    // ── convenience ──────────────────────────────────────────────

    /**
     * Adds a single provider-specific parameter.
     *
     * @param key   parameter name
     * @param value parameter value
     * @return this request for chaining
     */
    public LLMRequest withParameter(String key, Object value) {
        if (this.parameters == null) {
            this.parameters = new HashMap<>();
        }
        this.parameters.put(key, value);
        return this;
    }

    // ── getters for deterministic fields ─────────────────────────

    public Long getSeed() {
        return seed;
    }

    public void setSeed(Long seed) {
        this.seed = seed;
    }

    public boolean isDeterministic() {
        return deterministic;
    }

    public void setDeterministic(boolean deterministic) {
        this.deterministic = deterministic;
    }

    @Override
    public String toString() {
        return "LLMRequest{" +
                "prompt='" + (prompt != null && prompt.length() > 50
                        ? prompt.substring(0, 50) + "..."
                        : prompt)
                + '\'' +
                ", systemMessage=" + (systemMessage != null ? "'" + systemMessage + "'" : "null") +
                ", sessionId='" + sessionId + '\'' +
                ", tenantId='" + tenantId + '\'' +
                ", maxTokens=" + maxTokens +
                ", temperature=" + temperature +
                ", deterministic=" + deterministic +
                ", seed=" + seed +
                ", parameters=" + parameters +
                '}';
    }
}
