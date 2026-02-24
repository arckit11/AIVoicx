package com.vnova.core.bootstrap.properties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class DatabasePropertiesValidationTest {

    @Configuration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class
    })
    @EnableConfigurationProperties(DatabaseProperties.class)
    static class TestConfig {
    }

    @Test
    void missingPassword_failsContextLoad() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .run(context -> {
                    assertThat(context).hasFailed();
                    String fullMessage = collectExceptionChain(context.getStartupFailure());
                    assertThat(fullMessage).contains("spring.datasource.password must not be blank");
                });
    }

    @Test
    void validPassword_startsContext() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .withPropertyValues("spring.datasource.password=test-pass")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    DatabaseProperties props = context.getBean(DatabaseProperties.class);
                    assertThat(props.getPassword()).isEqualTo("test-pass");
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
