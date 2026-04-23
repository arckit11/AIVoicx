package com.vnova.core.turn.service;

import java.util.UUID;

/**
 * Queue abstraction for asynchronously processing accepted turns.
 *
 * <p>Implementations must be thread-safe. This interface supports both
 * in-memory queuing (development) and external queues like Kafka (production).</p>
 */
public interface QueueService {

    /**
     * Enqueues a turn id for background processing.
     *
     * <p>This method must not block the API thread; enqueueing should be immediate.</p>
     *
     * @param turnId the turn ID to queue
     */
    void enqueueTurn(UUID turnId);

    /**
     * Blocks until a turn is available from the queue and returns it.
     *
     * <p>This method is intended for background workers/consumers. It may block
     * indefinitely if no turns are queued.</p>
     *
     * @return the next turn ID from the queue (blocks until available)
     * @throws InterruptedException if the thread is interrupted while waiting
     */
    UUID takeTurn() throws InterruptedException;
}
