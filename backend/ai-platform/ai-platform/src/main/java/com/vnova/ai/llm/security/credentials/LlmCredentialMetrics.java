package com.vnova.ai.llm.security.credentials;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class LlmCredentialMetrics {

    private final MeterRegistry meterRegistry;

    public LlmCredentialMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordMissingSecret(String provider) {
        Counter.builder("llm_credentials_missing_total")
                .tag("provider", provider)
                .register(meterRegistry)
                .increment();
    }

    public void recordSecretLoadFailure(String provider) {
        Counter.builder("llm_credentials_load_failures_total")
                .tag("provider", provider)
                .register(meterRegistry)
                .increment();
    }

    public void recordAuthFailure(String provider) {
        Counter.builder("llm_provider_auth_failures_total")
                .tag("provider", provider)
                .register(meterRegistry)
                .increment();
    }

    public void recordRefreshFailure(String provider) {
        Counter.builder("llm_credentials_refresh_failures_total")
                .tag("provider", provider)
                .register(meterRegistry)
                .increment();
    }
}
