package com.vnova.core.memory.record.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Configuration for the pluggable memory-record module.
 */
@ConfigurationProperties(prefix = "vnova.memory.record")
@Validated
public class MemoryRecordProperties {

    private boolean enabled = true;

    @Min(1)
    private int defaultTtlSeconds = 3600;

    @Min(1)
    private int minTtlSeconds = 60;

    @Min(1)
    private int maxTtlSeconds = 604800;

    @Min(1)
    private int cacheTtlSeconds = 60;

    @Min(10)
    private int cacheMaxEntries = 1000;

    @Min(1)
    private int maxHistoryPerKey = 100;

    @Min(1000)
    private long expiryScanMs = 60000;

    @Min(0)
    @Max(5)
    private int writeRetryAttempts = 1;

    @NotBlank
    private String encryptionKey = "vnova-memory-default-key-change-me";

    private boolean requireUserInNamespace = false;

    private List<String> allowedNamespacePrefixes = List.of();

    private List<String> readRoles = List.of("ROLE_MEMORY_READ", "ROLE_MEMORY_WRITE", "ROLE_MEMORY_ADMIN");

    private List<String> writeRoles = List.of("ROLE_MEMORY_WRITE", "ROLE_MEMORY_ADMIN");

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getDefaultTtlSeconds() {
        return defaultTtlSeconds;
    }

    public void setDefaultTtlSeconds(int defaultTtlSeconds) {
        this.defaultTtlSeconds = defaultTtlSeconds;
    }

    public int getMinTtlSeconds() {
        return minTtlSeconds;
    }

    public void setMinTtlSeconds(int minTtlSeconds) {
        this.minTtlSeconds = minTtlSeconds;
    }

    public int getMaxTtlSeconds() {
        return maxTtlSeconds;
    }

    public void setMaxTtlSeconds(int maxTtlSeconds) {
        this.maxTtlSeconds = maxTtlSeconds;
    }

    public int getCacheTtlSeconds() {
        return cacheTtlSeconds;
    }

    public void setCacheTtlSeconds(int cacheTtlSeconds) {
        this.cacheTtlSeconds = cacheTtlSeconds;
    }

    public int getCacheMaxEntries() {
        return cacheMaxEntries;
    }

    public void setCacheMaxEntries(int cacheMaxEntries) {
        this.cacheMaxEntries = cacheMaxEntries;
    }

    public int getMaxHistoryPerKey() {
        return maxHistoryPerKey;
    }

    public void setMaxHistoryPerKey(int maxHistoryPerKey) {
        this.maxHistoryPerKey = maxHistoryPerKey;
    }

    public long getExpiryScanMs() {
        return expiryScanMs;
    }

    public void setExpiryScanMs(long expiryScanMs) {
        this.expiryScanMs = expiryScanMs;
    }

    public int getWriteRetryAttempts() {
        return writeRetryAttempts;
    }

    public void setWriteRetryAttempts(int writeRetryAttempts) {
        this.writeRetryAttempts = writeRetryAttempts;
    }

    public String getEncryptionKey() {
        return encryptionKey;
    }

    public void setEncryptionKey(String encryptionKey) {
        this.encryptionKey = encryptionKey;
    }

    public boolean isRequireUserInNamespace() {
        return requireUserInNamespace;
    }

    public void setRequireUserInNamespace(boolean requireUserInNamespace) {
        this.requireUserInNamespace = requireUserInNamespace;
    }

    public List<String> getAllowedNamespacePrefixes() {
        return allowedNamespacePrefixes;
    }

    public void setAllowedNamespacePrefixes(List<String> allowedNamespacePrefixes) {
        this.allowedNamespacePrefixes = allowedNamespacePrefixes;
    }

    public List<String> getReadRoles() {
        return readRoles;
    }

    public void setReadRoles(List<String> readRoles) {
        this.readRoles = readRoles;
    }

    public List<String> getWriteRoles() {
        return writeRoles;
    }

    public void setWriteRoles(List<String> writeRoles) {
        this.writeRoles = writeRoles;
    }
}
