package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.llm.usage.LlmCostCalculator;
import com.vnova.ai.llm.usage.TokenUsage;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

@Component
public class GeminiUsageMapper {

    private final LlmCostCalculator costCalculator;
    private final Clock clock;

    public GeminiUsageMapper(LlmCostCalculator costCalculator, Clock clock) {
        this.costCalculator = costCalculator;
        this.clock = clock;
    }

    public TokenUsage map(String model, GeminiDtos.UsageMetadata usageMetadata) {
        if (usageMetadata == null) {
            return TokenUsage.of(
                    "gemini",
                    model,
                    0, 0, 0, 0, 0, 0,
                    BigDecimal.ZERO,
                    Instant.now(clock)
            );
        }

        int prompt = safe(usageMetadata.promptTokenCount);
        int completion = safe(usageMetadata.candidatesTokenCount);
        int total = usageMetadata.totalTokenCount != null
                ? usageMetadata.totalTokenCount
                : prompt + completion;
        int thoughts = safe(usageMetadata.thoughtsTokenCount);
        int tool = safe(usageMetadata.toolUsePromptTokenCount);
        int cached = safe(usageMetadata.cachedContentTokenCount);

        BigDecimal cost = costCalculator.calculate("gemini", model, prompt, completion, cached);

        return TokenUsage.of(
                "gemini",
                model,
                prompt,
                completion,
                total,
                thoughts,
                tool,
                cached,
                cost,
                Instant.now(clock)
        );
    }

    private int safe(Integer value) {
        return value == null ? 0 : value;
    }
}

