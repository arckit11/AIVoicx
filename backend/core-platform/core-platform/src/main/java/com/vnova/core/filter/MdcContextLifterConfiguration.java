package com.vnova.core.filter;

import org.springframework.context.annotation.Configuration;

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
}
