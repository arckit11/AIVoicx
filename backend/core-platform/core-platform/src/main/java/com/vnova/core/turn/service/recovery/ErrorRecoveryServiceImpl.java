package com.vnova.core.turn.service.recovery;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implementation of ErrorRecoveryService.
 * Handles various TTS errors and implements fallback strategies.
 */
@Service
public class ErrorRecoveryServiceImpl implements ErrorRecoveryService {

    private static final Logger log = LoggerFactory.getLogger(ErrorRecoveryServiceImpl.class);

    // Error tracking (TODO: Replace with database)
    private final ConcurrentHashMap<UUID, AtomicInteger> errorCounts = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> cachedResponses = new ConcurrentHashMap<>();

    public ErrorRecoveryServiceImpl() {
        // Initialize some common cached responses
        cachedResponses.put("CONFIRMATION", "/audio/cached/please_confirm.mp3");
        cachedResponses.put("ERROR", "/audio/cached/something_went_wrong.mp3");
        cachedResponses.put("WELCOME", "/audio/cached/welcome.mp3");
    }

    @Override
    public Mono<String> handleSynthesisError(VoiceProcessingRequest request, Throwable error) {
        return Mono.fromCallable(() -> {
            log.warn("TTS synthesis error detected | turnId={} | error={}", 
                    request.getTurnId(), error.getMessage());
            
            // Track error attempt
            AtomicInteger count = errorCounts.computeIfAbsent(request.getTurnId(), k -> new AtomicInteger());
            int attempt = count.incrementAndGet();
            
            // Try fallback strategies
            
            // Strategy 1: Try cached response for common patterns
            String intent = (String) request.getMetadata().getOrDefault("intent", "");
            if (!intent.isEmpty()) {
                String cached = cachedResponses.getOrDefault(intent, null);
                if (cached != null) {
                    log.info("Using cached response | turnId={} | intent={}", request.getTurnId(), intent);
                    return cached;
                }
            }
            
            // Strategy 2: Fallback to Stub provider (always available)
            String fallbackAudio = "/audio/fallback/synthesis_failed_" + UUID.randomUUID() + ".mp3";
            log.info("Using fallback audio generation | turnId={} | fallbackPath={}", 
                    request.getTurnId(), fallbackAudio);
            
            return fallbackAudio;
        });
    }

    @Override
    public Mono<Boolean> isRetryable(Throwable error) {
        return Mono.fromCallable(() -> {
            String errorMsg = error != null ? error.getMessage() : "";
            
            // Retryable errors
            if (errorMsg.contains("timeout") || 
                errorMsg.contains("connection") || 
                errorMsg.contains("temporarily unavailable") ||
                errorMsg.contains("quota exceededed")) {
                return true;
            }
            
            // Non-retryable errors
            if (errorMsg.contains("authentication") ||
                errorMsg.contains("authorization") ||
                errorMsg.contains("invalid")) {
                return false;
            }
            
            // Default: check error type
            return !(error instanceof IllegalArgumentException || 
                    error instanceof IllegalStateException);
        });
    }

    @Override
    public Mono<String> getRecoveryHint(Throwable error) {
        return Mono.fromCallable(() -> {
            String errorMsg = error != null ? error.getMessage() : "unknown error";
            
            if (errorMsg.contains("timeout")) {
                return "Audio service is temporarily slow. Your response will be text-only. Try again in a moment.";
            }
            
            if (errorMsg.contains("connection") || errorMsg.contains("network")) {
                return "Network error occurred. Please check your connection and try again.";
            }
            
            if (errorMsg.contains("quota")) {
                return "Audio quota exceeded. Responses will be text-only for the rest of the hour.";
            }
            
            if (errorMsg.contains("authentication") || errorMsg.contains("authorization")) {
                return "Audio service configuration error. Please contact support.";
            }
            
            return "Audio generation temporarily unavailable. Your response is displayed as text.";
        });
    }

    @Override
    public Mono<String> generateFallbackText(String requestText, Throwable error) {
        return Mono.fromCallable(() -> {
            String errorMsg = error != null ? error.getMessage() : "unknown error";
            
            StringBuilder fallback = new StringBuilder();
            fallback.append(requestText);
            fallback.append("\n\n");
            
            if (errorMsg.contains("quota")) {
                fallback.append("[Audio unavailable - quota exceeded]");
            } else if (errorMsg.contains("timeout")) {
                fallback.append("[Audio generation timeout - text response provided]");
            } else if (errorMsg.contains("authentication")) {
                fallback.append("[Audio service configuration error]");
            } else {
                fallback.append("[Audio generation failed - text response provided]");
            }
            
            return fallback.toString();
        });
    }

    @Override
    public Mono<Void> recordErrorEvent(UUID turnId, Throwable error, boolean recovered) {
        return Mono.fromRunnable(() -> {
            log.info("Error event recorded | turnId={} | error={} | recovered={}",
                    turnId, 
                    error != null ? error.getClass().getSimpleName() : "UNKNOWN",
                    recovered);
            
            // In production, this would be sent to monitoring system
        });
    }

    @Override
    public Mono<String> attemptCachedResponse(String intent) {
        return Mono.fromCallable(() -> {
            String cached = cachedResponses.get(intent);
            if (cached != null) {
                log.info("Cached response found | intent={} | path={}", intent, cached);
            }
            return cached;
        });
    }
}
