package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.properties.DatabaseProperties;
import com.vnova.core.bootstrap.properties.SecurityProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression protection for secret configuration safety.
 * Proves that missing secrets cause a hard failure BEFORE
 * ApplicationReadyEvent.
 */
class SecretFailFastIntegrationTest {

    @Configuration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class
    })
    @EnableConfigurationProperties({ SecurityProperties.class, DatabaseProperties.class })
    static class TestConfig {
        @Bean
        public ReadinessTracker readinessTracker() {
            return new ReadinessTracker();
        }
    }

    static class ReadinessTracker implements ApplicationListener<ApplicationReadyEvent> {
        private final AtomicBoolean ready = new AtomicBoolean(false);

        @Override
        public void onApplicationEvent(ApplicationReadyEvent event) {
            ready.set(true);
        }

        public boolean isReady() {
            return ready.get();
        }
    }

    @Test
    void missingJwtSecret_preventsStartupAndEvent() {
        var builder = new SpringApplicationBuilder(TestConfig.class)
                .properties(
                        "spring.profiles.active=test",
                        "vnova.platform.environment=local",
                        "vnova.platform.tenant-mode=false",
                        "vnova.platform.max-session-timeout=60",
                        "spring.datasource.password=test-pass"
                // vnova.security.jwt-secret is missing
                );

        BeanCreationException ex = assertThrows(BeanCreationException.class,
                () -> builder.run(),
                "Application must fail to start when vnova.security.jwt-secret is missing");

        String message = collectExceptionChain(ex);
        assertTrue(message.contains("vnova.security.jwt-secret must be provided"),
                "Error message missing expected validation failure: " + message);
    }

    @Test
    void missingDbPassword_preventsStartup() {
        var builder = new SpringApplicationBuilder(TestConfig.class)
                .properties(
                        "spring.profiles.active=test",
                        "vnova.platform.environment=local",
                        "vnova.platform.tenant-mode=false",
                        "vnova.platform.max-session-timeout=60",
                        "vnova.security.jwt-secret=secret123"
                // spring.datasource.password is missing
                );

        BeanCreationException ex = assertThrows(BeanCreationException.class,
                () -> builder.run(),
                "Application must fail to start when spring.datasource.password is missing");

        String message = collectExceptionChain(ex);
        assertTrue(message.contains("spring.datasource.password must not be blank"),
                "Error message missing expected validation failure: " + message);
    }

    @Test
    void secretValue_isMaskedInLoggableToString() {
        // PROOF OF POLICY: toString() must mask secrets to prevent leakage in logs

        SecurityProperties securityProps = new SecurityProperties();
        securityProps.setJwtSecret("highly-sensitive-top-secret-key");

        String loggableString = securityProps.toString();
        assertFalse(loggableString.contains("highly-sensitive"), "Secret leaked in toString()");
        assertTrue(loggableString.contains("******"), "Secret not masked in toString()");

        DatabaseProperties dbProps = new DatabaseProperties();
        dbProps.setPassword("p4ssw0rd!");
        assertFalse(dbProps.toString().contains("p4ssw0rd"), "DB password leaked in toString()");
        assertTrue(dbProps.toString().contains("******"), "DB password not masked in toString()");
    }

    private String collectExceptionChain(Throwable t) {
        StringBuilder sb = new StringBuilder();
        while (t != null) {
            sb.append(t.getMessage()).append(" | ");
            t = t.getCause();
        }
        return sb.toString();
    }
}
