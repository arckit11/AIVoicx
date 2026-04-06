package com.vnova.ai.llm.context;

import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class ContextCopyingTaskDecoratorTest {

    @AfterEach
    void cleanup() {
        RequestContextHolder.clear();
        MDC.clear();
    }

    @Test
    void copiesAndRestoresMdcAndRequestContext() {
        RequestContext callerContext = new RequestContext(
                "tenant-1",
                "session-1",
                "request-1",
                "/ai/intent",
                "intent_detection",
                "corr-1"
        );
        RequestContextHolder.set(callerContext);
        MDC.put(MdcContextUtil.CORRELATION_ID, "corr-1");

        ContextCopyingTaskDecorator decorator = new ContextCopyingTaskDecorator();
        AtomicReference<String> observedCorrelation = new AtomicReference<>();
        AtomicReference<RequestContext> observedContext = new AtomicReference<>();

        Runnable decorated = decorator.decorate(() -> {
            observedCorrelation.set(MDC.get(MdcContextUtil.CORRELATION_ID));
            observedContext.set(RequestContextHolder.get());
        });

        RequestContextHolder.clear();
        MDC.clear();

        decorated.run();

        assertThat(observedCorrelation.get()).isEqualTo("corr-1");
        assertThat(observedContext.get()).isEqualTo(callerContext);
        assertThat(RequestContextHolder.get()).isNull();
        assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isNull();
    }

    @Test
    void propagatesCorrelationIntoAsyncExecutorTasks() throws InterruptedException {
        RequestContext callerContext = new RequestContext(
                "tenant-1",
                "session-1",
                "request-1",
                "/ai/intent",
                "intent_detection",
                "corr-async"
        );
        RequestContextHolder.set(callerContext);
        MDC.put(MdcContextUtil.CORRELATION_ID, "corr-async");

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(1);
        executor.setTaskDecorator(new ContextCopyingTaskDecorator());
        executor.initialize();

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> observedCorrelation = new AtomicReference<>();
        AtomicReference<RequestContext> observedContext = new AtomicReference<>();

        try {
            executor.execute(() -> {
                observedCorrelation.set(MDC.get(MdcContextUtil.CORRELATION_ID));
                observedContext.set(RequestContextHolder.get());
                latch.countDown();
            });

            assertThat(latch.await(2, TimeUnit.SECONDS)).isTrue();
            assertThat(observedCorrelation.get()).isEqualTo("corr-async");
            assertThat(observedContext.get()).isEqualTo(callerContext);
        } finally {
            executor.shutdown();
        }
    }
}
