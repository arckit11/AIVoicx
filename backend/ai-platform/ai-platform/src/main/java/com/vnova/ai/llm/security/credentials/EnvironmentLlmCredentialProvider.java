package com.vnova.ai.llm.security.credentials;

import com.vnova.ai.config.LlmProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class EnvironmentLlmCredentialProvider implements LlmCredentialProvider {

    private final LlmProperties llmProperties;
    private final Clock clock;
    private final LlmCredentialMetrics metrics;
    private final Duration refreshInterval;
    private final Map<String, ProviderCredential> cache;

    public EnvironmentLlmCredentialProvider(
            LlmProperties llmProperties,
            Clock clock,
            LlmCredentialMetrics metrics,
            @Value("${vnova.llm.credentials.refresh-interval:PT15M}") Duration refreshInterval
    ) {
        this.llmProperties = llmProperties;
        this.clock = clock;
        this.metrics = metrics;
        this.refreshInterval = refreshInterval;
        this.cache = new ConcurrentHashMap<>();
    }

    @Override
    public ProviderCredential getCredential(String provider, String tenantId) {
        String key = cacheKey(provider, tenantId);
        ProviderCredential cached = cache.get(key);

        if (cached == null || cached.isExpired(Instant.now(clock))) {
            return loadAndCache(provider, tenantId);
        }
        return cached;
    }

    @Override
    public void refreshCredential(String provider, String tenantId) {
        try {
            loadAndCache(provider, tenantId);
        } catch (RuntimeException ex) {
            metrics.recordRefreshFailure(normalizeProvider(provider));
            throw ex;
        }
    }

    private ProviderCredential loadAndCache(String provider, String tenantId) {
        String normalizedProvider = normalizeProvider(provider);
        String key = cacheKey(provider, tenantId);

        try {
            String secret = resolveSecret(normalizedProvider);
            if (secret == null || secret.isBlank()) {
                metrics.recordMissingSecret(normalizedProvider);
                throw new CredentialAccessException("Missing credential for provider " + normalizedProvider);
            }

            Instant now = Instant.now(clock);
            ProviderCredential credential = new ProviderCredential(
                    normalizedProvider,
                    "key",
                    secret,
                    now,
                    now.plus(refreshInterval)
            );
            cache.put(key, credential);
            return credential;
        } catch (CredentialAccessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            metrics.recordSecretLoadFailure(normalizedProvider);
            throw new CredentialAccessException("Failed to load credential for provider " + normalizedProvider, ex);
        }
    }

    private String resolveSecret(String provider) {
        if ("gemini".equals(provider)) {
            return llmProperties.getApiKey();
        }
        throw new CredentialAccessException("Unsupported provider for credential resolution: " + provider);
    }

    private String cacheKey(String provider, String tenantId) {
        String normalizedProvider = normalizeProvider(provider);
        if (tenantId == null || tenantId.isBlank()) {
            return normalizedProvider + "::global";
        }
        return normalizedProvider + "::" + tenantId;
    }

    private String normalizeProvider(String provider) {
        if (provider == null || provider.isBlank()) {
            return "unknown";
        }
        return provider.toLowerCase(Locale.ROOT);
    }
}
