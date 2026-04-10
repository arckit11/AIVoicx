package com.vnova.core.turn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Ensures turns from the same session are processed sequentially.
 * Prevents out-of-order execution and race conditions.
 */
@Service
public class TurnSequencer {

    private static final Logger log = LoggerFactory.getLogger(TurnSequencer.class);

    private final Map<UUID, TurnQueue> sessionQueues = new ConcurrentHashMap<>();

    /**
     * Wrap turn processing to ensure sequential execution per session.
     */
    public <T> Mono<T> sequencedProcess(UUID sessionId, Mono<T> turnProcessor) {
        return Mono.fromCallable(() -> {
            TurnQueue queue = sessionQueues.computeIfAbsent(sessionId, k -> new TurnQueue());
            return queue;
        }).flatMap(queue -> {
            // Acquire turn slot
            return queue.acquireSlot()
                    .flatMap(slot -> {
                        // Process turn
                        return turnProcessor
                                .doFinally(signal -> {
                                    // Release slot for next turn
                                    queue.releaseSlot();
                                    
                                    // Clean up empty queues
                                    if (queue.isEmpty()) {
                                        sessionQueues.remove(sessionId);
                                    }
                                });
                    });
        });
    }

    /**
     * Queue for managing sequential turn processing.
     */
    private static class TurnQueue {
        private static final Logger log = LoggerFactory.getLogger(TurnQueue.class);
        private final ConcurrentLinkedQueue<Mono<Void>> waitingTurns = new ConcurrentLinkedQueue<>();
        private volatile boolean processing = false;

        Mono<Void> acquireSlot() {
            if (!processing) {
                processing = true;
                return Mono.empty();
            }

            // Queue this turn and wait
            Mono<Void> waitForSlot = Mono.create(sink -> {
                waitingTurns.offer(Mono.fromRunnable(sink::success));
            });

            return waitForSlot;
        }

        void releaseSlot() {
            Mono<Void> nextWaiter = waitingTurns.poll();
            if (nextWaiter != null) {
                nextWaiter.subscribe();
            } else {
                processing = false;
                log.debug("Turn queue slot released");
            }
        }

        boolean isEmpty() {
            return waitingTurns.isEmpty() && !processing;
        }
    }
}
