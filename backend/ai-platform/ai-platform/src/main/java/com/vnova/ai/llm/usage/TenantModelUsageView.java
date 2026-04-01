package com.vnova.ai.llm.usage;

import java.math.BigDecimal;

public record TenantModelUsageView(
        String tenantId,
        String provider,
        String model,
        Long promptTokens,
        Long completionTokens,
        Long totalTokens,
        BigDecimal totalCost
) {
}

