package com.vnova.ai.llm.usage;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/internal/llm-usage")
public class LlmUsageController {

    private final TenantUsageQueryService queryService;

    public LlmUsageController(TenantUsageQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/summary")
    public Mono<List<TenantModelUsageView>> summary(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        return queryService.summarizeByTenantAndModelReactive(tenantId, from, to);
    }
}
