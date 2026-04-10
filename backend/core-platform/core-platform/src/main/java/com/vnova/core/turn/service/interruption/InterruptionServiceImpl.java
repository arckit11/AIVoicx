package com.vnova.core.turn.service.interruption;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Implementation of InterruptionService.
 * Manages user interruptions during TTS output.
 */
@Service
public class InterruptionServiceImpl implements InterruptionService {

    private static final Logger log = LoggerFactory.getLogger(InterruptionServiceImpl.class);

    private final ConcurrentHashMap<UUID, SessionInterruptionState> sessionStates = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Boolean> interruptibleActions = new ConcurrentHashMap<>();

    public InterruptionServiceImpl() {
        // Initialize which actions can be interrupted
        interruptibleActions.put("INFO_LOOKUP", true);
        interruptibleActions.put("SEARCH", true);
        interruptibleActions.put("BROWSE", true);
        interruptibleActions.put("ADD_TO_CART", true);
        
        // These cannot be interrupted
        interruptibleActions.put("PAYMENT_CONFIRMATION", false);
        interruptibleActions.put("DELETE_CONFIRMATION", false);
        interruptibleActions.put("SECURITY_VERIFICATION", false);
    }

    private static class SessionInterruptionState {
        final UUID sessionId;
        final AtomicBoolean isUserSpeaking = new AtomicBoolean(false);
        final AtomicBoolean shouldStop = new AtomicBoolean(false);
        final AtomicLong audioElapsedMs = new AtomicLong(0);
        long lastInterruptionTimeMs = 0;

        SessionInterruptionState(UUID sessionId) {
            this.sessionId = sessionId;
        }
    }

    @Override
    public Mono<Void> registerUserInterruption(UUID sessionId, UUID turnId, long audioTimestampMs) {
        return Mono.fromRunnable(() -> {
            SessionInterruptionState state = sessionStates.computeIfAbsent(sessionId, SessionInterruptionState::new);
            state.isUserSpeaking.set(true);
            state.lastInterruptionTimeMs = System.currentTimeMillis();
            
            log.info("User interruption detected | sessionId={} | turnId={} | audioTimeMs={}",
                    sessionId, turnId, audioTimestampMs);
        });
    }

    @Override
    public Mono<Void> stopSpeaking(UUID sessionId, long gracefulShutdownMs) {
        return Mono.fromRunnable(() -> {
            SessionInterruptionState state = sessionStates.computeIfAbsent(sessionId, SessionInterruptionState::new);
            state.shouldStop.set(true);
            
            log.info("Stop speaking requested | sessionId={} | gracefulShutdownMs={}", 
                    sessionId, gracefulShutdownMs);
            
            // Simulate graceful shutdown
            try {
                Thread.sleep(Math.min(gracefulShutdownMs, 100));  // Cap at 100ms to not block
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            
            state.shouldStop.set(false);
        });
    }

    @Override
    public Mono<Boolean> isUserSpeaking(UUID sessionId) {
        return Mono.fromCallable(() -> {
            SessionInterruptionState state = sessionStates.get(sessionId);
            return state != null && state.isUserSpeaking.get();
        });
    }

    @Override
    public Mono<Long> getAudioElapsedTimeMs(UUID sessionId) {
        return Mono.fromCallable(() -> {
            SessionInterruptionState state = sessionStates.get(sessionId);
            return state != null ? state.audioElapsedMs.get() : 0L;
        });
    }

    @Override
    public Mono<Boolean> canInterrupt(String actionType) {
        return Mono.fromCallable(() -> 
            interruptibleActions.getOrDefault(actionType.toUpperCase(), true)  // Default: can interrupt
        );
    }

    @Override
    public Mono<Void> recordInterruptionEvent(
            UUID sessionId,
            UUID turnId,
            long interruptedAtMs,
            long shutdownTimeMs
    ) {
        return Mono.fromRunnable(() -> {
            log.info("Interruption event recorded | sessionId={} | turnId={} | interruptedAtMs={} | shutdownMs={}",
                    sessionId, turnId, interruptedAtMs, shutdownTimeMs);
        });
    }
}
