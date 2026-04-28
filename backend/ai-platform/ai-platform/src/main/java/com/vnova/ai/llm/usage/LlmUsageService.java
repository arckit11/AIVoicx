package com.vnova.ai.llm.usage;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.util.Map;
import reactor.core.publisher.Mono;

@Service
public class LlmUsageService {

    private static final Logger log = LoggerFactory.getLogger(LlmUsageService.class);

    private final LlmUsageRepository repository;
    private final LlmUsageEventPublisher eventPublisher;
    private final LlmUsageMetrics metrics;

    public LlmUsageService(
            LlmUsageRepository repository,
            LlmUsageEventPublisher eventPublisher,
            LlmUsageMetrics metrics
    ) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.metrics = metrics;
    }

    @SuppressWarnings("null")
    public Mono<Void> captureReactive(LlmRequest request, LlmResponse response) {
        validate(response.tokenUsage());

        String endpoint = extractEndpoint(request.metadata());
        LlmUsageRecord record = LlmUsageRecord.from(
                request.tenantId(),
                request.sessionId(),
                request.requestId(),
                endpoint,
                request.useCase(),
                response.tokenUsage()
        );

        LlmUsageEvent event = LlmUsageEvent.of(
                request.tenantId(),
                request.sessionId(),
                request.requestId(),
                endpoint,
                request.useCase(),
                response.tokenUsage()
        );

        return repository.save(record)
                .doOnNext(saved -> {
                    log.info(
                            "LLM_USAGE tenant={} session={} request={} provider={} model={} promptTokens={} completionTokens={} totalTokens={} cost={}",
                            request.tenantId(),
                            request.sessionId(),
                            request.requestId(),
                            response.provider(),
                            response.model(),
                            response.tokenUsage().promptTokens(),
                            response.tokenUsage().completionTokens(),
                            response.tokenUsage().totalTokens(),
                            response.tokenUsage().estimatedCost()
                    );
                    metrics.record(request.tenantId(), response.provider(), response.model(), response.tokenUsage());
                    eventPublisher.publish(event);
                })
                .then();
    }

    public void capture(LlmRequest request, LlmResponse response) {
        captureReactive(request, response).toFuture().join();
    }

    private void validate(TokenUsage usage) {
        if (usage == null) {
            throw new IllegalArgumentException("Token usage must not be null");
        }
        if (usage.promptTokens() < 0 || usage.completionTokens() < 0 || usage.totalTokens() < 0) {
            throw new IllegalArgumentException("Token counts must be >= 0");
        }
    }

    private String extractEndpoint(Map<String, Object> metadata) {
        if (metadata == null) {
            return "unknown";
        }
        Object endpoint = metadata.getOrDefault("endpoint", "unknown");
        return String.valueOf(endpoint);
    }
}

