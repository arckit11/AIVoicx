package com.vnova.ai.llm.usage;

import org.springframework.stereotype.Component;

@Component
public class ModelPricingRegistry {

    private final PricingProperties pricingProperties;

    public ModelPricingRegistry(PricingProperties pricingProperties) {
        this.pricingProperties = pricingProperties;
    }

    public ModelPricing getPricing(String provider, String model) {
        PricingProperties.ProviderPricing providerPricing =
                pricingProperties.getProviders().get(provider);

        if (providerPricing == null) {
            throw new IllegalArgumentException("No pricing config for provider: " + provider);
        }

        ModelPricing pricing = providerPricing.getModels().get(model);
        if (pricing == null) {
            throw new IllegalArgumentException(
                    "No pricing config for provider=" + provider + ", model=" + model);
        }

        return pricing;
    }
}

