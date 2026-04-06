package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.llm.usage.LlmCostCalculator;
import com.vnova.ai.llm.usage.ModelPricing;
import com.vnova.ai.llm.usage.ModelPricingRegistry;
import com.vnova.ai.llm.usage.PricingProperties;
import com.vnova.ai.llm.usage.TokenUsage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiUsageMapperTest {

    @Test
    void map_normalizes_fields_and_computes_cost() {
        PricingProperties properties = new PricingProperties();
        PricingProperties.ProviderPricing providerPricing = new PricingProperties.ProviderPricing();
        providerPricing.setModels(Map.of(
                "gemini-2.5-flash",
                new ModelPricing(
                        new BigDecimal("0.30"),
                        new BigDecimal("2.50"),
                        new BigDecimal("0.03")
                )));
        properties.setProviders(Map.of("gemini", providerPricing));

        Clock fixedClock = Clock.fixed(Instant.parse("2026-03-09T10:00:00Z"), ZoneOffset.UTC);
        GeminiUsageMapper mapper = new GeminiUsageMapper(
                new LlmCostCalculator(new ModelPricingRegistry(properties)),
                fixedClock
        );

        GeminiDtos.UsageMetadata usageMetadata = new GeminiDtos.UsageMetadata();
        usageMetadata.promptTokenCount = 100;
        usageMetadata.candidatesTokenCount = 50;
        usageMetadata.thoughtsTokenCount = 10;
        usageMetadata.toolUsePromptTokenCount = 5;
        usageMetadata.cachedContentTokenCount = 2;

        TokenUsage usage = mapper.map("gemini-2.5-flash", usageMetadata);

        assertThat(usage.provider()).isEqualTo("gemini");
        assertThat(usage.model()).isEqualTo("gemini-2.5-flash");
        assertThat(usage.promptTokens()).isEqualTo(100);
        assertThat(usage.completionTokens()).isEqualTo(50);
        assertThat(usage.totalTokens()).isEqualTo(150);
        assertThat(usage.thoughtsTokens()).isEqualTo(10);
        assertThat(usage.toolUsePromptTokens()).isEqualTo(5);
        assertThat(usage.cachedContentTokens()).isEqualTo(2);
        assertThat(usage.estimatedCost()).isEqualByComparingTo("0.00015506");
        assertThat(usage.capturedAt()).isEqualTo(Instant.parse("2026-03-09T10:00:00Z"));
    }
}

