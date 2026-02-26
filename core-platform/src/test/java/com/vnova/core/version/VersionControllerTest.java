package com.vnova.core.version;

import com.vnova.core.bootstrap.CoreStartupOrchestrator;
import com.vnova.core.bootstrap.ReadinessService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VersionControllerTest {

    @Test
    void versionEndpointReturnsRuntimeVersionInfo() {
        VersionService versionService = mock(VersionService.class);
        ReadinessService readinessService = mock(ReadinessService.class);
        CoreStartupOrchestrator startupOrchestrator = mock(CoreStartupOrchestrator.class);

        when(versionService.getVersionInfo()).thenReturn(new VersionInfo(
                "core-platform",
                "1.0.0",
                "1.0.0+8",
                "2026-02-26T08:00:00Z",
                "abc1234",
                "DEV",
                Instant.parse("2026-02-26T09:00:00Z")));
        when(readinessService.isReady()).thenReturn(true);
        when(startupOrchestrator.getBootInstanceId()).thenReturn("boot-1");
        when(versionService.getServiceIdentity("boot-1")).thenReturn(new ServiceIdentity(
                "core-platform",
                "1.0.0",
                "1.0.0+8",
                "abc1234",
                "DEV",
                "boot-1",
                Instant.parse("2026-02-26T09:00:00Z")));

        WebTestClient client = WebTestClient
                .bindToController(new VersionController(versionService, readinessService, startupOrchestrator))
                .build();

        client.get().uri("/api/system/version")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.serviceName").isEqualTo("core-platform")
                .jsonPath("$.version").isEqualTo("1.0.0")
                .jsonPath("$.buildVersion").isEqualTo("1.0.0+8")
                .jsonPath("$.buildTime").isEqualTo("2026-02-26T08:00:00Z")
                .jsonPath("$.commitHash").isEqualTo("abc1234")
                .jsonPath("$.environment").isEqualTo("DEV");
    }

    @Test
    void systemStatusEndpointReturnsServiceIdentity() {
        VersionService versionService = mock(VersionService.class);
        ReadinessService readinessService = mock(ReadinessService.class);
        CoreStartupOrchestrator startupOrchestrator = mock(CoreStartupOrchestrator.class);

        when(readinessService.isReady()).thenReturn(false);
        when(startupOrchestrator.getBootInstanceId()).thenReturn("boot-2");
        when(versionService.getServiceIdentity("boot-2")).thenReturn(new ServiceIdentity(
                "core-platform",
                "1.0.1",
                "1.0.1+1",
                "def5678",
                "STAGING",
                "boot-2",
                Instant.parse("2026-02-26T09:00:00Z")));

        WebTestClient client = WebTestClient
                .bindToController(new VersionController(versionService, readinessService, startupOrchestrator))
                .build();

        client.get().uri("/api/system/status")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("STARTING")
                .jsonPath("$.serviceIdentity.serviceName").isEqualTo("core-platform")
                .jsonPath("$.serviceIdentity.version").isEqualTo("1.0.1")
                .jsonPath("$.serviceIdentity.commitHash").isEqualTo("def5678");
    }
}
