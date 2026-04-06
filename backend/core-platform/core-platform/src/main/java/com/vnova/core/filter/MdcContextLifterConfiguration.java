package com.vnova.core.filter;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Hooks;
import reactor.core.publisher.Operators;

/**
 * Configuration that registers the MDC-lifting Reactor hook at startup.
 *
 * <p>
 * This ensures that tenantId and sessionId are available in MDC across all
 * thread boundaries within reactive pipelines — mandatory for structured
 * logging
 * in WebFlux.
 * </p>
 */
@Configuration
public class MdcContextLifterConfiguration {

    private static final String HOOK_KEY = "vnova-mdc-context-lifter";

    @PostConstruct
    public void registerHook() {
        Hooks.onEachOperator(HOOK_KEY,
                Operators.lift((scannable, subscriber) -> new MdcContextLifter<>(subscriber)));
    }

    @PreDestroy
    public void cleanupHook() {
        Hooks.resetOnEachOperator(HOOK_KEY);
    }
}
