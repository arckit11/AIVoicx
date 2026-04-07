package com.vnova.core.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;
import jakarta.annotation.PostConstruct;
import jakarta.validation.constraints.NotBlank;

@Configuration
@ConfigurationProperties(prefix = "data.protection")
@Validated
public class EncryptionProperties {
    /**
     * Base64-encoded 256-bit AES key, injected from environment or external config.
     */
    @NotBlank(message = "Encryption key must be provided via environment variable or external config (data.protection.encryption-key)")
    private String encryptionKey;

    public String getEncryptionKey() {
        return encryptionKey;
    }

    public void setEncryptionKey(String encryptionKey) {
        this.encryptionKey = encryptionKey;
    }

    @PostConstruct
    public void validate() {
        if (encryptionKey == null || encryptionKey.trim().isEmpty()) {
            throw new IllegalStateException(
                    "Encryption key must be provided via environment variable or external config (data.protection.encryption-key)");
        }
        byte[] keyBytes;
        try {
            keyBytes = java.util.Base64.getDecoder().decode(encryptionKey);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Encryption key must be base64-encoded", e);
        }
        if (keyBytes.length != 32) {
            throw new IllegalStateException("Encryption key must be a base64-encoded 256-bit (32-byte) value");
        }
    }
}
