package com.vnova.core.turn.service;

import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * @deprecated Use {@link InMemoryTurnQueueService} instead.
 *
 * <p>This class has been superseded by InMemoryTurnQueueService which uses
 * BlockingQueue for proper producer/consumer semantics and includes the
 * takeTurn() method for background worker consumption.</p>
 */
@Deprecated(since = "1.0", forRemoval = true)
public class InMemoryQueueService implements QueueService {

    private static final Logger log = LoggerFactory.getLogger(InMemoryQueueService.class);

    private final ConcurrentLinkedQueue<UUID> queue = new ConcurrentLinkedQueue<>();

    @Override
    public void enqueueTurn(UUID turnId) {
        queue.offer(turnId);
        log.info("Turn enqueued in-memory | turn_id={} | queue_size={}", turnId, queue.size());
    }

    @Override
    public UUID takeTurn() throws InterruptedException {
        throw new UnsupportedOperationException("Use InMemoryTurnQueueService instead");
    }
}
