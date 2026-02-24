package com.vnova.core.config;

import com.vnova.core.bootstrap.properties.RestClientProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configuration for outbound reactive WebClients (AI platform, execution
 * layer).
 */
@Configuration
public class RestClientConfig {

    private final RestClientProperties properties;

    public RestClientConfig(RestClientProperties properties) {
        this.properties = properties;
    }

    @Bean
    public WebClient aiPlatformClient() {
        return WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .build();
    }

    @Bean
    public WebClient executionLayerClient() {
        return WebClient.builder()
                .baseUrl(properties.getExecutionLayerUrl())
                .build();
    }
}
