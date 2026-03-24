package com.vnova.core.bootstrap.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * Fail-fast configuration for outbound REST clients.
 */
@ConfigurationProperties(prefix = "vnova.rest")
@Validated
public class RestClientProperties {

    /**
     * Primary base URL for the AI Platform.
     */
    @NotBlank(message = "vnova.rest.base-url must be provided")
    private String baseUrl;

    /**
     * Base URL for the Execution Layer.
     */
    @NotBlank(message = "vnova.rest.execution-layer-url must be provided")
    private String executionLayerUrl;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        if (baseUrl == null || !baseUrl.trim().toLowerCase().startsWith("https://")) {
            throw new IllegalArgumentException("AI Platform base URL must use HTTPS (vnova.rest.base-url)");
        }
        this.baseUrl = baseUrl;
    }

    public String getExecutionLayerUrl() {
        return executionLayerUrl;
    }

    public void setExecutionLayerUrl(String executionLayerUrl) {
        if (executionLayerUrl == null || !executionLayerUrl.trim().toLowerCase().startsWith("https://")) {
            throw new IllegalArgumentException("Execution Layer base URL must use HTTPS (vnova.rest.execution-layer-url)");
        }
        this.executionLayerUrl = executionLayerUrl;
    }
}
