package com.vnova.core.controller;

import com.vnova.core.bootstrap.CoreStartupOrchestrator;
import com.vnova.core.config.CorePlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.mockito.Mockito.when;

@WebFluxTest(HealthController.class)
class HealthControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private CoreStartupOrchestrator startupOrchestrator;

    @MockitoBean
    private CorePlatformProperties properties;

    @Test
    void healthReturnsStartingBeforeInitialization() {
        when(startupOrchestrator.isSystemReady()).thenReturn(false);
        when(properties.getName()).thenReturn("test-platform");
        when(properties.getVersion()).thenReturn("0.0.1-test");

        webTestClient.get().uri("/api/v1/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("STARTING")
                .jsonPath("$.serviceName").isEqualTo("test-platform");
    }

    @Test
    void healthReturnsUpAfterInitialization() {
        when(startupOrchestrator.isSystemReady()).thenReturn(true);
        when(properties.getName()).thenReturn("test-platform");
        when(properties.getVersion()).thenReturn("0.0.1-test");

        webTestClient.get().uri("/api/v1/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.serviceName").isEqualTo("test-platform");
    }
}
