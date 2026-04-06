package com.vnova.ai.llm.audit;

public enum LlmAuditStatus {
    REQUEST_RECEIVED,
    PROMPT_SANITIZED,
    REQUEST_BLOCKED,
    PROVIDER_CALL_STARTED,
    PROVIDER_RESPONSE_RECEIVED,
    PROVIDER_FAILURE
}
