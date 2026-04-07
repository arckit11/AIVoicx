package com.vnova.ai.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class LlmPropertiesValidationTest {

    @Configuration
    @EnableAutoConfiguration
    @EnableConfigurationProperties(LlmProperties.class)
    static class TestConfig {
    }

    @Test
    void missingApiKey_failsContextLoad() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .run(context -> {
                    assertThat(context).hasFailed();
                    String fullMessage = collectExceptionChain(context.getStartupFailure());
                    assertThat(fullMessage).contains("vnova.llm.api-key must be provided");
                });
    }

    @Test
    void missingModel_failsContextLoad() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .withPropertyValues("vnova.llm.api-key=test-key")
                .run(context -> {
                    assertThat(context).hasFailed();
                    String fullMessage = collectExceptionChain(context.getStartupFailure());
                    assertThat(fullMessage).contains("vnova.llm.model must be provided");
                });
    }

    @Test
    void validConfig_startsContext() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .withPropertyValues(
                        "vnova.llm.api-key=test-key",
                        "vnova.llm.model=test-model",
                        "vnova.llm.max-tokens=1000",
                        "vnova.llm.temperature=0.7",
                        "vnova.llm.deterministic=false")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    LlmProperties props = context.getBean(LlmProperties.class);
                    assertThat(props.getApiKey()).isEqualTo("test-key");
                });
    }

    private static String collectExceptionChain(Throwable throwable) {
        StringBuilder sb = new StringBuilder();
        Throwable current = throwable;
        while (current != null) {
            if (current.getMessage() != null) {
                sb.append(current.getMessage()).append(" | ");
            }
            current = current.getCause();
        }
        return sb.toString();
    }
}
