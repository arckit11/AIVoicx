package com.vnova.ai.llm.usage;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LlmCostCalculatorTest {

    @Test
    void calculate_includes_input_output_and_cached_costs() {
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

        LlmCostCalculator calculator = new LlmCostCalculator(new ModelPricingRegistry(properties));
        BigDecimal cost = calculator.calculate("gemini", "gemini-2.5-flash", 1000, 500, 200);

        assertThat(cost).isEqualByComparingTo("0.00155600");
    }
}

