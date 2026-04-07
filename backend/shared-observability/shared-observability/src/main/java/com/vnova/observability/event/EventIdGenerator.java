package com.vnova.observability.event;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Generates deterministic event IDs.
 */
public class EventIdGenerator {

    private final AtomicLong sequence = new AtomicLong();

    public String generate() {
        long seq = sequence.incrementAndGet();
        return UUID.nameUUIDFromBytes(("event-" + seq).getBytes()).toString();
    }
}