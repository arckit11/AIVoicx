package com.vnova.ai.llm.config;

import com.vnova.ai.llm.api.LlmClient;
import com.vnova.ai.llm.provider.gemini.GeminiAdapter;

import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.context.ContextCopyingTaskDecorator;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationProperties;
import com.vnova.ai.llm.usage.PricingProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.time.Clock;

@Configuration
@EnableAsync
@EnableConfigurationProperties({
        LlmProperties.class,
        PricingProperties.class,
        PromptSanitizationProperties.class
})
public class LlmModuleConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean(name = "llmUsageExecutor")
    public TaskExecutor llmUsageExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("llm-usage-");
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(1000);
        executor.setTaskDecorator(new ContextCopyingTaskDecorator());
        executor.initialize();
        return executor;
    }

    

    @Bean
public LlmClient geminiClient(LlmProperties properties) {
    return new GeminiAdapter(properties.getGemini().getApiKey());
}
}
