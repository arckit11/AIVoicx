package com.vnova.core.bootstrap.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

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
        this.baseUrl = baseUrl;
    }

    public String getExecutionLayerUrl() {
        return executionLayerUrl;
    }

    public void setExecutionLayerUrl(String executionLayerUrl) {
        this.executionLayerUrl = executionLayerUrl;
    }
}
