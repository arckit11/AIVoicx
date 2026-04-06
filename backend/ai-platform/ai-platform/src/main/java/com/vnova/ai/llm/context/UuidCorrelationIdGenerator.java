package com.vnova.ai.llm.context;

import org.springframework.stereotype.Component;
import com.vnova.ai.utils.DeterministicUUID;

import java.util.concurrent.atomic.AtomicLong;

@Component
public class UuidCorrelationIdGenerator implements CorrelationIdGenerator {

    // deterministic sequence counter
    private static final AtomicLong COUNTER = new AtomicLong(1);

    @Override
    public String generate() {
        long seed = COUNTER.getAndIncrement();
        return DeterministicUUID.fromSeed(seed).toString();
    }
}