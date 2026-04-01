package com.vnova.ai.llm.observability.logging;

public final class LogEventNames {

    public static final String LLM_REQUEST_RECEIVED = "LLM_REQUEST_RECEIVED";
    public static final String LLM_PROMPT_SANITIZED = "LLM_PROMPT_SANITIZED";
    public static final String LLM_REQUEST_BLOCKED = "LLM_REQUEST_BLOCKED";
    public static final String LLM_PROVIDER_CALL_STARTED = "LLM_PROVIDER_CALL_STARTED";
    public static final String LLM_PROVIDER_CALL_COMPLETED = "LLM_PROVIDER_CALL_COMPLETED";
    public static final String LLM_PROVIDER_CALL_FAILED = "LLM_PROVIDER_CALL_FAILED";
    public static final String LLM_USAGE_RECORDED = "LLM_USAGE_RECORDED";
    public static final String LLM_AUDIT_RECORDED = "LLM_AUDIT_RECORDED";
    public static final String LLM_FLOW_COMPLETED = "LLM_FLOW_COMPLETED";

    private LogEventNames() {
    }
}
