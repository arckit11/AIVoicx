package com.vnova.ai.llm.usage;

import java.math.BigDecimal;

public record ModelPricing(
        BigDecimal inputCostPerMillionTokens,
        BigDecimal outputCostPerMillionTokens,
        BigDecimal cachedInputCostPerMillionTokens
) {
}

