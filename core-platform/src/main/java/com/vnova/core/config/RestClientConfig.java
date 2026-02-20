package com.vnova.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configuration for outbound reactive WebClients (AI platform, execution
 * layer).
 */
@Configuration
public class RestClientConfig {

    @Bean
    public WebClient aiPlatformClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8082/api/v1")
                .build();
    }

    @Bean
    public WebClient executionLayerClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8083/api/v1")
                .build();
    }
}
