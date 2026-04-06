package com.vnova.ai.llm.usage;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class LlmUsageMetrics {

    private final MeterRegistry registry;

    public LlmUsageMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void record(String tenantId, String provider, String model, TokenUsage usage) {
        Counter.builder("llm_requests_total")
                .tag("tenant", tenantId)
                .tag("provider", provider)
                .tag("model", model)
                .register(registry)
                .increment();

        Counter.builder("llm_prompt_tokens_total")
                .tag("tenant", tenantId)
                .tag("provider", provider)
                .tag("model", model)
                .register(registry)
                .increment(usage.promptTokens());

        Counter.builder("llm_completion_tokens_total")
                .tag("tenant", tenantId)
                .tag("provider", provider)
                .tag("model", model)
                .register(registry)
                .increment(usage.completionTokens());

        Counter.builder("llm_total_tokens_total")
                .tag("tenant", tenantId)
                .tag("provider", provider)
                .tag("model", model)
                .register(registry)
                .increment(usage.totalTokens());

        Counter.builder("llm_cost_total")
                .tag("tenant", tenantId)
                .tag("provider", provider)
                .tag("model", model)
                .register(registry)
                .increment(safeDouble(usage.estimatedCost()));
    }

    private double safeDouble(BigDecimal value) {
        return value == null ? 0.0 : value.doubleValue();
    }
}

