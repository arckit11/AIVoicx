package com.vnova.ai.llm.security.credentials;

import java.time.Instant;

public record ProviderCredential(
        String provider,
        String queryParameterName,
        String secret,
        Instant loadedAt,
        Instant expiresAt
) {
    public boolean isExpired(Instant now) {
        return expiresAt != null && now != null && !now.isBefore(expiresAt);
    }
}
