package com.vnova.ai.llm.usage;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "vnova.llm.pricing")
public class PricingProperties {

    private Map<String, ProviderPricing> providers = new HashMap<>();

    public Map<String, ProviderPricing> getProviders() {
        return providers;
    }

    public void setProviders(Map<String, ProviderPricing> providers) {
        this.providers = providers;
    }

    public static class ProviderPricing {
        private Map<String, ModelPricing> models = new HashMap<>();

        public Map<String, ModelPricing> getModels() {
            return models;
        }

        public void setModels(Map<String, ModelPricing> models) {
            this.models = models;
        }
    }
}

