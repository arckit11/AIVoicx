package com.vnova.core.decision.intent.ambiguity;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import com.vnova.contracts.decision.intent.SupportedIntent;

/**
 * Configurable, deterministic thresholds and required-entity rules for ambiguity detection.
 */
@Component
@ConfigurationProperties(prefix = "vnova.decision.ambiguity")
public class IntentAmbiguityProperties {

    /**
     * Confidence at/above this value is considered reliable (assuming required entities are present).
     */
    private double reliableThreshold = 0.70;

    /**
     * Confidence below this value is always considered ambiguous.
     */
    private double ambiguousThreshold = 0.50;

    /**
     * Required entity keys per intent. Missing/blank required entities mark an intent as ambiguous.
     */
    private Map<SupportedIntent, List<String>> requiredEntities = defaultRequiredEntities();

    public double getReliableThreshold() {
        return reliableThreshold;
    }

    public void setReliableThreshold(double reliableThreshold) {
        this.reliableThreshold = reliableThreshold;
    }

    public double getAmbiguousThreshold() {
        return ambiguousThreshold;
    }

    public void setAmbiguousThreshold(double ambiguousThreshold) {
        this.ambiguousThreshold = ambiguousThreshold;
    }

    public Map<SupportedIntent, List<String>> getRequiredEntities() {
        return requiredEntities;
    }

    public void setRequiredEntities(Map<SupportedIntent, List<String>> requiredEntities) {
        this.requiredEntities = requiredEntities != null ? requiredEntities : defaultRequiredEntities();
    }

    private static Map<SupportedIntent, List<String>> defaultRequiredEntities() {
        var map = new EnumMap<SupportedIntent, List<String>>(SupportedIntent.class);
        map.put(SupportedIntent.PRODUCT_SEARCH, List.of("query"));
        map.put(SupportedIntent.PRODUCT_DETAILS, List.of("productId"));
        map.put(SupportedIntent.ADD_TO_CART, List.of("productId", "quantity"));
        map.put(SupportedIntent.REMOVE_FROM_CART, List.of("productId"));
        map.put(SupportedIntent.ORDER_STATUS, List.of("orderId"));
        return map;
    }
}

