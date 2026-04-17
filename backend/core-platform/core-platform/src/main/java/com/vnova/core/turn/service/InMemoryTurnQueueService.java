package com.vnova.core.turn.service;

import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Thread-safe in-memory queue implementation for turn scheduling.
 *
 * <p>Uses {@link BlockingQueue} to ensure thread-safe producer/consumer semantics.
 * Enqueueing is non-blocking; dequeueing blocks until a turn is available.
 * This implementation is suitable for development and MVP deployments.
 * For production, replace with Kafka or similar distributed queue.</p>
 */
@Component
public class InMemoryTurnQueueService implements QueueService {

    private static final Logger log = LoggerFactory.getLogger(InMemoryTurnQueueService.class);

    private final BlockingQueue<UUID> queue = new LinkedBlockingQueue<>();

    /**
     * Enqueues a turn for background processing.
     *
     * <p>This operation is non-blocking and returns immediately. The turn is
     * added to the queue and becomes available to workers via {@link #takeTurn()}.</p>
     *
     * @param turnId the turn ID to queue
     */
    @Override
    public void enqueueTurn(UUID turnId) {
        boolean offered = queue.offer(turnId);
        if (offered) {
            log.debug("Turn enqueued | turn_id={} | queue_size={}", turnId, queue.size());
        } else {
            log.warn("Failed to enqueue turn (queue may be full) | turn_id={}", turnId);
        }
    }

    /**
     * Blocks until a turn is available and returns it.
     *
     * <p>This method is intended for background worker threads. It will block
     * indefinitely until a turn is enqueued. Useful for processing loops like:</p>
     * <pre>
     * while (true) {
     *     UUID turnId = queueService.takeTurn();
     *     processTurn(turnId);
     * }
     * </pre>
     *
     * @return the next turn ID from the queue
     * @throws InterruptedException if the thread is interrupted while waiting
     */
    @Override
    public UUID takeTurn() throws InterruptedException {
        UUID turnId = queue.take();
        log.debug("Turn dequeued for processing | turn_id={} | queue_size={}", turnId, queue.size());
        return turnId;
    }

    /**
     * Returns the current queue size (approximate, for monitoring).
     *
     * @return the number of turns pending in the queue
     */
    public int getQueueSize() {
        return queue.size();
    }
}
