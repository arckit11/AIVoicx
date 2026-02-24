package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.properties.MemoryProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class MemoryPropertiesValidationTest {

    @Configuration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class
    })
    @EnableConfigurationProperties(MemoryProperties.class)
    static class TestConfig {
    }

    @Test
    void missingMemoryConfig_failsContextLoad() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .run(context -> {
                    assertThat(context).hasFailed();
                    String fullMessage = collectExceptionChain(context.getStartupFailure());
                    assertThat(fullMessage).contains("vnova.memory.fail-on-startup");
                });
    }

    @Test
    void validMemoryConfig_startsContext() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .withPropertyValues("vnova.memory.fail-on-startup=false")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    MemoryProperties props = context.getBean(MemoryProperties.class);
                    assertThat(props.getFailOnStartup()).isFalse();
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
