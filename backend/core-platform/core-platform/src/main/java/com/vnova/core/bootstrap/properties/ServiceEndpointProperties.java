package com.vnova.core.bootstrap.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Fail-fast configuration for outbound service endpoints.
 */
@ConfigurationProperties(prefix = "vnova.rest")
@Validated
public class ServiceEndpointProperties {

    @NotBlank(message = "vnova.rest.base-url must be provided")
    private String baseUrl;

    @NotBlank(message = "vnova.rest.execution-layer-url must be provided")
    private String executionLayerUrl;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("AI Platform base URL cannot be empty (vnova.rest.base-url)");
        }
        this.baseUrl = baseUrl;
    }

    public String getExecutionLayerUrl() {
        return executionLayerUrl;
    }

    public void setExecutionLayerUrl(String executionLayerUrl) {
        if (executionLayerUrl == null || executionLayerUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("Execution Layer base URL cannot be empty (vnova.rest.execution-layer-url)");
        }
        this.executionLayerUrl = executionLayerUrl;
    }
}
