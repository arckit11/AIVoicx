package com.vnova.ai.llm.usage;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class LlmCostCalculator {

    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");

    private final ModelPricingRegistry pricingRegistry;

    public LlmCostCalculator(ModelPricingRegistry pricingRegistry) {
        this.pricingRegistry = pricingRegistry;
    }

    public BigDecimal calculate(
            String provider,
            String model,
            int promptTokens,
            int completionTokens,
            int cachedContentTokens
    ) {
        ModelPricing pricing = pricingRegistry.getPricing(provider, model);

        BigDecimal inputCost = pricing.inputCostPerMillionTokens()
                .multiply(BigDecimal.valueOf(promptTokens))
                .divide(ONE_MILLION, 8, RoundingMode.HALF_UP);

        BigDecimal outputCost = pricing.outputCostPerMillionTokens()
                .multiply(BigDecimal.valueOf(completionTokens))
                .divide(ONE_MILLION, 8, RoundingMode.HALF_UP);

        BigDecimal cacheCost = pricing.cachedInputCostPerMillionTokens() == null
                ? BigDecimal.ZERO
                : pricing.cachedInputCostPerMillionTokens()
                .multiply(BigDecimal.valueOf(cachedContentTokens))
                .divide(ONE_MILLION, 8, RoundingMode.HALF_UP);

        return inputCost.add(outputCost).add(cacheCost).setScale(8, RoundingMode.HALF_UP);
    }
}

