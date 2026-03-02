package com.vnova.core.memory.record.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.memory.record.service.MemoryRecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MemoryRecordControllerTest {

    private MemoryRecordService service;
    private WebTestClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        service = mock(MemoryRecordService.class);
        client = WebTestClient.bindToController(new MemoryRecordController(service)).build();
    }

    @Test
    void getMemoryReturnsRecord() {
        when(service.get("core:agent:s1", "k1", null)).thenReturn(Mono.just(sampleResponse(2)));

        client.get().uri("/memory/core:agent:s1/k1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.version").isEqualTo(2)
                .jsonPath("$.key").isEqualTo("k1");
    }

    @Test
    void queryReturnsPagedPayload() {
        MemoryRecordQueryResponse response = new MemoryRecordQueryResponse(
                List.of(sampleResponse(1), sampleResponse(2)), 0, 50, 2);
        when(service.query(any(), any(), any(), isNull(), anyInt(), anyInt())).thenReturn(Mono.just(response));

        client.get().uri("/memory?page=0&size=50")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.total").isEqualTo(2)
                .jsonPath("$.items.length()").isEqualTo(2);
    }

    @Test
    void createEndpointReturnsCreatedStatus() throws Exception {
        CreateMemoryRecordRequest request = new CreateMemoryRecordRequest(
                null, "core", "agent", "s1", null, "k1", mapper.readTree("{\"a\":1}"),
                300, Map.of(), "tester", null);
        when(service.create(any())).thenReturn(Mono.just(sampleResponse(1)));

        client.post().uri("/memory")
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.version").isEqualTo(1);
    }

    @Test
    void historyEndpointReturnsFlux() {
        when(service.history("core:agent:s1", "k1", 0, 50))
                .thenReturn(Flux.just(sampleResponse(1), sampleResponse(2)));

        client.get().uri("/memory/history/core:agent:s1/k1?page=0&size=50")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(MemoryRecordResponse.class)
                .hasSize(2);
    }

    private MemoryRecordResponse sampleResponse(long version) {
        return new MemoryRecordResponse(
                UUID.randomUUID(),
                "core:agent:s1",
                "core",
                "agent",
                "s1",
                null,
                "k1",
                mapper.createObjectNode().put("v", version),
                version,
                Instant.now(),
                Instant.now(),
                300,
                Instant.now().plusSeconds(300),
                Map.of("source", "test"),
                "tester",
                "checksum",
                false);
    }
}
