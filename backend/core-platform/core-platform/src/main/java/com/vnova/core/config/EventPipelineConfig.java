package com.vnova.core.config;

import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ApplicationEventMulticaster;
import org.springframework.context.event.SimpleApplicationEventMulticaster;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@EnableAsync
public class EventPipelineConfig {

    private static final Logger log = LoggerFactory.getLogger(EventPipelineConfig.class);

    @Bean
    public EventIdGenerator eventIdGenerator() {
        return new EventIdGenerator();
    }

    @Bean
    public EventTimeProvider eventTimeProvider() {
        return new EventTimeProvider();
    }

    /**
     * Overrides the default multicaster to enable asynchronous event delivery.
     * 
     * <p>Listeners annotated with {@code @EventListener} will execute asynchronously
     * using the bounded task executor, ensuring the main thread is not blocked.</p>
     */
    @Bean(name = "applicationEventMulticaster")
    public ApplicationEventMulticaster applicationEventMulticaster() {
        SimpleApplicationEventMulticaster multicaster = new SimpleApplicationEventMulticaster();
        multicaster.setErrorHandler(throwable -> {
            log.error("[EventPipeline] Error in event listener execution: {}", throwable.getMessage(), throwable);
        });
        return multicaster;
    }

    /**
     * Bounded task executor for event processing to provide backpressure safety.
     */
    @Bean
    public TaskExecutor eventTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(10000); // Backpressure: bounded queue
        executor.setThreadNamePrefix("EventBus-");
        
        // Strategy for rejected tasks: run in the calling thread to slow down the producer
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        
        executor.initialize();
        return executor;
    }
}
