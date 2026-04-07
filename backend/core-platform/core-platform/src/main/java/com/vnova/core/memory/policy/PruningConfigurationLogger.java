package com.vnova.core.memory.policy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Logs the effective pruning configuration at startup so operators can
 * verify that the correct profile values are active without inspecting
 * YAML files or environment variables.
 */
@Component
public class PruningConfigurationLogger {

    private static final Logger log = LoggerFactory.getLogger(PruningConfigurationLogger.class);

    private final PruningProperties properties;

    public PruningConfigurationLogger(PruningProperties properties) {
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logEffectiveConfiguration() {
        if (!properties.isEnabled()) {
            log.warn("[PRUNING] Context pruning is DISABLED. "
                    + "No token evaluation or summarization will occur.");
            return;
        }

        int safeMarginTokens = (int) (properties.getMaxTokens()
                * (properties.getTriggerPercentage() / 100.0));

        log.info("[PRUNING] Context pruning configuration active | "
                + "maxTokens={} | triggerPercentage={}% | safeMarginThreshold={} tokens",
                properties.getMaxTokens(),
                properties.getTriggerPercentage(),
                safeMarginTokens);
    }
}
