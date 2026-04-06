package com.vnova.core.bootstrap.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Validated configuration properties for the security subsystem.
 * Encapsulates sensitive values like JWT secrets.
 */
@ConfigurationProperties(prefix = "vnova.security")
@Validated
public class SecurityProperties {

    @NotBlank(message = "vnova.security.jwt-secret must be provided")
    private String jwtSecret;

    private long tokenExpirationSeconds = 3600;

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public long getTokenExpirationSeconds() {
        return tokenExpirationSeconds;
    }

    public void setTokenExpirationSeconds(long tokenExpirationSeconds) {
        this.tokenExpirationSeconds = tokenExpirationSeconds;
    }

    @Override
    public String toString() {
        return "SecurityProperties{" +
                "jwtSecret='******'" +
                ", tokenExpirationSeconds=" + tokenExpirationSeconds +
                '}';
    }
}
