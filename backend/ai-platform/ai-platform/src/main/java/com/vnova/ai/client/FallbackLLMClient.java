package com.vnova.ai.client;

import com.vnova.ai.error.LLMException;
import com.vnova.ai.event.LLMErrorEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import reactor.core.publisher.Mono;

import java.util.Objects;

/**
 * Fallback-aware decorator for the LLM client stack.
 *
 * <p>
 * When the <b>primary</b> provider fails (after all retries are exhausted),
 * this decorator routes the <em>same</em> request to a pre-configured
 * <b>fallback</b> provider. The fallback is invoked through the standard
 * {@link LLMClient} abstraction interface, ensuring full provider isolation.
 * </p>
 *
 * <h3>Event emission</h3>
 * <p>
 * When the primary provider fails and fallback <b>succeeds</b>, no additional
 * event is emitted (the primary's event was already emitted by
 * {@link RetryableLLMClient}).
 * </p>
 * <p>
 * When <b>both</b> primary and fallback fail, exactly one
 * {@link LLMErrorEvent} is emitted for the <em>final</em> fallback failure.
 * This is the true terminal error for the request.
 * </p>
 *
 * <h3>Fallback guarantees</h3>
 * <ul>
 * <li>Fallback is triggered <b>exactly once</b> per request — there are no
 * recursive fallback loops.</li>
 * <li>The fallback provider is wrapped in
 * {@link TimeoutLLMClient} + {@link SafeLLMClient} for full timeout
 * protection and error normalisation.</li>
 * <li>If the fallback also fails, the fallback error is surfaced to the
 * caller (the original primary error is suppressed).</li>
 * <li>Fallback activation and outcomes are logged with structured MDC
 * context for observability.</li>
 * </ul>
 *
 * <h3>Composition order</h3>
 * 
 * <pre>{@code
 * FallbackLLMClient (outermost, @Primary)
 *   → RetryableLLMClient (retry + primary event emission)
 *       → SafeLLMClient (error normalisation)
 *           → TimeoutLLMClient (timeout enforcement)
 *               → Raw Provider Adapter
 * }</pre>
 *
 * @since 1.0.0
 */
public final class FallbackLLMClient implements LLMClient {

        private static final Logger log = LoggerFactory.getLogger(FallbackLLMClient.class);

        private final LLMClient primary;
        private final LLMClient fallback;
        private final String fallbackProviderName;
        private final ApplicationEventPublisher eventPublisher;

        /**
         * @param primary              the fully-wrapped primary client (retry + safe +
         *                             timeout)
         * @param fallback             the fallback client (must implement
         *                             {@link LLMClient})
         * @param fallbackProviderName human-readable name of the fallback provider for
         *                             logging
         * @param eventPublisher       platform event publisher for final-failure events
         *                             (nullable)
         */
        public FallbackLLMClient(LLMClient primary, LLMClient fallback,
                        String fallbackProviderName,
                        ApplicationEventPublisher eventPublisher) {
                this.primary = Objects.requireNonNull(primary, "primary client must not be null");
                this.fallback = Objects.requireNonNull(fallback, "fallback client must not be null");
                this.fallbackProviderName = Objects.requireNonNull(fallbackProviderName,
                                "fallbackProviderName must not be null");
                this.eventPublisher = eventPublisher;
        }

        /**
         * Convenience constructor without event publisher (for testing).
         */
        public FallbackLLMClient(LLMClient primary, LLMClient fallback,
                        String fallbackProviderName) {
                this(primary, fallback, fallbackProviderName, null);
        }

        @Override
        public Mono<LLMResponse> invoke(LLMRequest request) {
                return primary.invoke(request)
                                .onErrorResume(LLMException.class, primaryError -> {

                                        // ── Structured log: fallback activation ──
                                        try (MDC.MDCCloseable pMdc = MDC.putCloseable("primaryProvider",
                                                        primary.providerName());
                                                        MDC.MDCCloseable fMdc = MDC.putCloseable("fallbackProvider",
                                                                        fallbackProviderName);
                                                        MDC.MDCCloseable eMdc = MDC.putCloseable("errorType",
                                                                        primaryError.errorType().name());
                                                        MDC.MDCCloseable mMdc = MDC.putCloseable("model",
                                                                        primaryError.model() != null
                                                                                        ? primaryError.model()
                                                                                        : "unknown");
                                                        MDC.MDCCloseable cMdc = MDC.putCloseable("correlationId",
                                                                        request.requestId() != null
                                                                                        ? request.requestId()
                                                                                        : "UNKNOWN")) {
                                                log.warn("Primary provider failed [{}]: {}. Activating fallback.",
                                                                primaryError.errorType(), primaryError.getMessage());
                                        }

                                        // Invoke fallback exactly once — no recursive fallback wrapping
                                        return fallback.invoke(request)
                                                        .doOnSuccess(response -> {
                                                                // ── Structured log: fallback success ──
                                                                try (MDC.MDCCloseable pMdc = MDC.putCloseable(
                                                                                "primaryProvider",
                                                                                primary.providerName());
                                                                                MDC.MDCCloseable fMdc = MDC
                                                                                                .putCloseable("fallbackProvider",
                                                                                                                fallbackProviderName);
                                                                                MDC.MDCCloseable cMdc = MDC
                                                                                                .putCloseable("correlationId",
                                                                                                                request.requestId() != null
                                                                                                                                ? request.requestId()
                                                                                                                                : "UNKNOWN")) {
                                                                        log.info("Fallback provider responded successfully.");
                                                                }
                                                        })
                                                        .onErrorResume(fallbackError -> Mono.deferContextual(ctx -> {
                                                                String fbErrorType = fallbackError instanceof LLMException llmFb
                                                                                ? llmFb.errorType().name()
                                                                                : "UNKNOWN";
                                                                String fbModel = fallbackError instanceof LLMException llmFb2
                                                                                ? llmFb2.model()
                                                                                : "unknown";

                                                                // ── Structured log: fallback also failed ──
                                                                try (MDC.MDCCloseable pMdc = MDC.putCloseable(
                                                                                "primaryProvider",
                                                                                primary.providerName());
                                                                                MDC.MDCCloseable fMdc = MDC
                                                                                                .putCloseable("fallbackProvider",
                                                                                                                fallbackProviderName);
                                                                                MDC.MDCCloseable eMdc = MDC
                                                                                                .putCloseable("errorType",
                                                                                                                fbErrorType);
                                                                                MDC.MDCCloseable mMdc = MDC
                                                                                                .putCloseable("model",
                                                                                                                fbModel);
                                                                                MDC.MDCCloseable cMdc = MDC
                                                                                                .putCloseable("correlationId",
                                                                                                                request.requestId() != null
                                                                                                                                ? request.requestId()
                                                                                                                                : "UNKNOWN")) {
                                                                        log.error("Fallback provider also failed [{}]: {}",
                                                                                        fbErrorType,
                                                                                        fallbackError.getMessage());
                                                                }

                                                                // Emit event for the true final failure
                                                                if (fallbackError instanceof LLMException fbEx
                                                                                && eventPublisher != null) {
                                                                        String tenantId = ctx.getOrDefault("tenantId",
                                                                                        "SYSTEM");
                                                                        String sessionId = ctx.getOrDefault("sessionId",
                                                                                        "SYSTEM");

                                                                        try {
                                                                                eventPublisher.publishEvent(
                                                                                                new LLMErrorEvent(
                                                                                                                tenantId,
                                                                                                                sessionId,
                                                                                                                fallbackProviderName,
                                                                                                                fbEx.model(),
                                                                                                                fbEx.errorType(),
                                                                                                                fbEx.getMessage(),
                                                                                                                fbEx.timestamp(),
                                                                                                                fbEx.requestId()));
                                                                        } catch (Exception pubEx) {
                                                                                log.warn("Failed to publish LLMErrorEvent "
                                                                                                +
                                                                                                "for fallback failure: {}",
                                                                                                pubEx.getMessage());
                                                                        }
                                                                }
                                                                return Mono.error(fallbackError);
                                                        }));
                                });
        }

        @Override
        public String providerName() {
                return primary.providerName() + " (fallback: " + fallbackProviderName + ")";
        }
}
