package com.vnova.ai.llm.security.credentials;

import com.vnova.ai.config.LlmProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnvironmentLlmCredentialProviderTest {

    @Test
    void loadsCredentialAndSupportsRefresh() {
        LlmProperties properties = baseProperties();
        properties.setApiKey("initial-secret");

        EnvironmentLlmCredentialProvider provider = new EnvironmentLlmCredentialProvider(
                properties,
                Clock.fixed(Instant.parse("2026-03-09T12:00:00Z"), ZoneOffset.UTC),
                new LlmCredentialMetrics(new SimpleMeterRegistry()),
                Duration.ofMinutes(15)
        );

        ProviderCredential first = provider.getCredential("gemini", null);
        assertThat(first.secret()).isEqualTo("initial-secret");

        properties.setApiKey("rotated-secret");
        provider.refreshCredential("gemini", null);

        ProviderCredential rotated = provider.getCredential("gemini", null);
        assertThat(rotated.secret()).isEqualTo("rotated-secret");
    }

    @Test
    void missingSecretFailsWithControlledError() {
        LlmProperties properties = baseProperties();
        properties.setApiKey(" ");

        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        EnvironmentLlmCredentialProvider provider = new EnvironmentLlmCredentialProvider(
                properties,
                Clock.systemUTC(),
                new LlmCredentialMetrics(registry),
                Duration.ofMinutes(15)
        );

        assertThatThrownBy(() -> provider.getCredential("gemini", null))
                .isInstanceOf(CredentialAccessException.class)
                .hasMessageContaining("Missing credential for provider gemini")
                .hasMessageNotContaining("rotated-secret");

        double missing = registry.get("llm_credentials_missing_total")
                .tag("provider", "gemini")
                .counter()
                .count();
        assertThat(missing).isEqualTo(1.0);
    }

    @Test
    void unsupportedProviderFailsAndRecordsRefreshFailure() {
        LlmProperties properties = baseProperties();
        properties.setApiKey("api-key");

        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        EnvironmentLlmCredentialProvider provider = new EnvironmentLlmCredentialProvider(
                properties,
                Clock.systemUTC(),
                new LlmCredentialMetrics(registry),
                Duration.ofMinutes(15)
        );

        assertThatThrownBy(() -> provider.refreshCredential("unknown-provider", null))
                .isInstanceOf(CredentialAccessException.class)
                .hasMessageContaining("Unsupported provider");

        double failures = registry.get("llm_credentials_refresh_failures_total")
                .tag("provider", "unknown-provider")
                .counter()
                .count();
        assertThat(failures).isEqualTo(1.0);
    }

    private LlmProperties baseProperties() {
        LlmProperties properties = new LlmProperties();
        properties.setModel("gemini-2.5-flash");
        properties.setMaxTokens(512);
        properties.setTemperature(0.2);
        return properties;
    }
}
