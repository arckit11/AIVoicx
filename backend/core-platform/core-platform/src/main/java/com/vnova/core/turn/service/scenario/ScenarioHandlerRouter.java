package com.vnova.core.turn.service.scenario;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.service.context.ConversationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Routes requests to appropriate scenario handlers based on context.
 * Adapts speech output strategy to conversation type.
 */
@Service
public class ScenarioHandlerRouter {

    private static final Logger log = LoggerFactory.getLogger(ScenarioHandlerRouter.class);

    /**
     * Determine which scenario this request falls into.
     */
    public Mono<ConversationScenario> determineScenario(
            VoiceProcessingRequest request,
            ConversationContext context
    ) {
        return Mono.fromCallable(() -> {
            // Check for critical action
            Object isCritical = request.getMetadata().get("isCriticalAction");
            if (isCritical instanceof Boolean && (boolean) isCritical) {
                return ConversationScenario.CRITICAL_ACTION;
            }

            // Check for ambiguity
            Object isAmbiguous = request.getMetadata().get("isAmbiguous");
            if (isAmbiguous instanceof Boolean && (boolean) isAmbiguous) {
                return ConversationScenario.AMBIGUOUS_REQUEST;
            }

            // Check for error
            Object hasError = request.getMetadata().get("hasError");
            if (hasError instanceof Boolean && (hasError) instanceof Boolean && (boolean) hasError) {
                return ConversationScenario.ERROR_STATE;
            }

            // Check for background operation
            Object isBackground = request.getMetadata().get("isBackground");
            if (isBackground instanceof Boolean && (boolean) isBackground) {
                return ConversationScenario.BACKGROUND_PROCESS;
            }

            // Check response type
            Object responseType = request.getMetadata().get("responseType");
            if ("LISTING".equals(responseType)) {
                return ConversationScenario.LIST_RESULTS;
            }

            // Check if multi-turn
            if (context != null && context.getTurnNumber() > 1) {
                return ConversationScenario.MULTI_TURN_CONVERSATION;
            }

            // Default: Quick query
            return ConversationScenario.QUICK_QUERY;
        })
        .doOnNext(scenario -> 
            log.info("Scenario determined | scenario={} | description={}",
                    scenario, scenario.getDescription())
        );
    }

    /**
     * Get specific handling instructions for this scenario.
     */
    public Mono<ScenarioHandler> getHandler(ConversationScenario scenario) {
        return Mono.just(new ScenarioHandler(scenario));
    }

    /**
     * Handler for a specific scenario with customized behavior.
     */
    public static class ScenarioHandler {
        private final ConversationScenario scenario;

        public ScenarioHandler(ConversationScenario scenario) {
            this.scenario = scenario;
        }

        public ConversationScenario getScenario() {
            return scenario;
        }

        public boolean shouldSummarize() {
            return scenario.getStrategy() == ConversationScenario.SpeechStrategy.SYNTHESIZE_SUMMARY;
        }

        public boolean shouldConfirm() {
            return scenario.isRequiresConfirmation();
        }

        public boolean isContextAware() {
            return scenario.isContextAware();
        }

        public int getMaxResponseDurationMs() {
            return scenario.getMaxDurationMs();
        }

        public String getOptimizedPrompt(String originalPrompt) {
            return switch (scenario) {
                case CRITICAL_ACTION -> "CONFIRM: " + originalPrompt;
                case AMBIGUOUS_REQUEST -> "CLARIFY: " + originalPrompt;
                case QUICK_QUERY -> truncateToLength(originalPrompt, 100);
                case LIST_RESULTS -> "SUMMARY: " + truncateToLength(originalPrompt, 150);
                case ERROR_STATE -> "ERROR: " + originalPrompt;
                default -> originalPrompt;
            };
        }

        private String truncateToLength(String text, int maxLength) {
            if (text.length() <= maxLength) return text;
            return text.substring(0, maxLength) + "...";
        }
    }
}
