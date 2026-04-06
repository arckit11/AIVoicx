package com.vnova.ai.llm.security.credentials;

public interface LlmCredentialProvider {
    ProviderCredential getCredential(String provider, String tenantId);

    void refreshCredential(String provider, String tenantId);
}
