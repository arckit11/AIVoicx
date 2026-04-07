package com.vnova.core.bootstrap;

import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Tracks the number of active WebSessions in the system.
 */
@Component
public class SessionTracker implements WebFilter {

    private final AtomicLong activeSessions = new AtomicLong(0);

    @Override
    public @org.springframework.lang.NonNull Mono<Void> filter(
            @org.springframework.lang.NonNull ServerWebExchange exchange,
            @org.springframework.lang.NonNull WebFilterChain chain) {
        return Mono.defer(() -> exchange.getSession())
                .flatMap(session -> chain.filter(exchange))
                .switchIfEmpty(Mono.defer(() -> chain.filter(exchange)));
    }

    /**
     * @return Current number of active sessions (estimated).
     */
    public long getActiveSessionCount() {
        return activeSessions.get();
    }

    /**
     * Increment active session count.
     */
    public void increment() {
        activeSessions.incrementAndGet();
    }

    /**
     * Decrement active session count.
     */
    public void decrement() {
        activeSessions.decrementAndGet();
    }
}
