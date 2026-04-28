package com.vnova.core.agent;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Executes platform-managed agent work with timeout enforcement.
 */
@Component
public class AgentExecutionRunner implements DisposableBean {

    private static final AtomicInteger THREAD_COUNTER = new AtomicInteger(1);

    private final AgentExecutionProperties properties;
    private final ExecutorService executorService;

    public AgentExecutionRunner(AgentExecutionProperties properties) {
        this.properties = Objects.requireNonNull(properties, "AgentExecutionProperties must not be null");
        this.executorService = Executors.newCachedThreadPool(threadFactory());
    }

    public <T> T execute(String agentId, String operation, Callable<T> task) {
        Future<T> future = executorService.submit(task);
        try {
            return future.get(properties.getExecutionTimeoutMs(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new AgentExecutionTimeoutException(agentId, operation, properties.getExecutionTimeoutMs(), ex);
        } catch (InterruptedException ex) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Agent execution interrupted while waiting for completion", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(cause);
        }
    }

    public <T> Mono<T> executeReactive(String agentId, String operation, java.util.function.Supplier<Mono<T>> task) {
        return Mono.defer(() -> {
                    Mono<T> result = task.get();
                    if (result == null) {
                        return Mono.error(new IllegalStateException("Agent task returned null Mono"));
                    }
                    return result;
                })
                .timeout(java.time.Duration.ofMillis(properties.getExecutionTimeoutMs()))
                .onErrorMap(TimeoutException.class,
                        ex -> new AgentExecutionTimeoutException(agentId, operation,
                                properties.getExecutionTimeoutMs(), ex));
    }

    @Override
    public void destroy() {
        executorService.shutdownNow();
    }

    private ThreadFactory threadFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("vnova-agent-exec-" + THREAD_COUNTER.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
    }
}
