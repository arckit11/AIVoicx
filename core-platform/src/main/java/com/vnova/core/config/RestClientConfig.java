package com.vnova.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Configuration for outbound REST clients (AI platform, execution layer).
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient aiPlatformClient() {
        return RestClient.builder()
                .baseUrl("http://localhost:8082/api/v1")
                .build();
    }

    @Bean
    public RestClient executionLayerClient() {
        return RestClient.builder()
                .baseUrl("http://localhost:8083/api/v1")
                .build();
    }
}
