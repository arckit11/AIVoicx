package com.vnova.core.controller;

import com.vnova.core.bootstrap.ReadinessService;
import com.vnova.core.config.CorePlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.mockito.Mockito.when;

@WebFluxTest(controllers = HealthController.class, properties = "vnova.platform.environment=local")
class HealthControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ReadinessService readinessService;

    @MockitoBean
    private CorePlatformProperties properties;

    @Test
    void healthReturnsStartingBeforeInitialization() {
        when(readinessService.isReady()).thenReturn(false);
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
        when(readinessService.isReady()).thenReturn(true);
        when(properties.getName()).thenReturn("test-platform");
        when(properties.getVersion()).thenReturn("0.0.1-test");

        webTestClient.get().uri("/api/v1/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.serviceName").isEqualTo("test-platform");
    }

    @Test
    void readyReturnsNotReadyBeforeInitialization() {
        when(readinessService.isReady()).thenReturn(false);

        webTestClient.get().uri("/api/v1/ready")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("NOT_READY")
                .jsonPath("$.timestamp").doesNotExist();
    }

    @Test
    void readyReturnsUpAfterInitialization() {
        when(readinessService.isReady()).thenReturn(true);

        webTestClient.get().uri("/api/v1/ready")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.timestamp").doesNotExist();
    }
}
