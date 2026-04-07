package com.vnova.observability.event;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Provides deterministic timestamps for events.
 */
public class EventTimeProvider {

    private final AtomicLong sequence = new AtomicLong();

    public Instant now() {
        return Instant.ofEpochMilli(sequence.incrementAndGet());
    }
}