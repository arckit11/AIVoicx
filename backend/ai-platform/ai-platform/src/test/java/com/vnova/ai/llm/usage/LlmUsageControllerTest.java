package com.vnova.ai.llm.usage;

import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LlmUsageControllerTest {

    @Test
    void summaryRunsThroughReactiveBoundary() {
        TenantUsageQueryService queryService = new TenantUsageQueryService() {
            @Override
            public reactor.core.publisher.Mono<List<TenantModelUsageView>> summarizeByTenantAndModelReactive(
                    String tenantId,
                    Instant from,
                    Instant to
            ) {
                return reactor.core.publisher.Mono.just(List.of(new TenantModelUsageView(
                        tenantId,
                        "gemini",
                        "gemini-1.5-pro",
                        10L,
                        20L,
                        30L,
                        BigDecimal.ONE)));
            }
        };

        LlmUsageController controller = new LlmUsageController(queryService);

        StepVerifier.create(controller.summary("tenant-1", Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-02T00:00:00Z")))
                .assertNext(results -> {
                    assertThat(results).hasSize(1);
                    assertThat(results.get(0).tenantId()).isEqualTo("tenant-1");
                })
                .verifyComplete();
    }
}
