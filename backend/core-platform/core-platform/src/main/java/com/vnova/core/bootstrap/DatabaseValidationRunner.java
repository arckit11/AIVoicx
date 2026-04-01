package com.vnova.core.bootstrap;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

/**
 * Fail-fast database validator that runs on application startup.
 * Ensures the configured database is reachable and responding correctly
 * before the application is fully available for traffic.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5) // Run very early, but allow basic infrastructure setup
@EnableConfigurationProperties(DatabaseValidationRunner.DatabaseValidationConfig.class)
public class DatabaseValidationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseValidationRunner.class);
    private final DatabaseClient databaseClient;
    private final DatabaseValidationConfig config;

    public DatabaseValidationRunner(DatabaseClient databaseClient, DatabaseValidationConfig config) {
        this.databaseClient = databaseClient;
        this.config = config;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!config.isValidationEnabled()) {
            log.info("[BOOTSTRAP] Database validation is disabled");
            return;
        }

        log.info("[BOOTSTRAP] Validating database connectivity...");
        try {
            // Attempt a simple connectivity check
            Map<String, Object> result = databaseClient.sql("SELECT 1").fetch().first().block();

            if (result != null && !result.isEmpty()) {
                log.info("[BOOTSTRAP] Database validated successfully");
            } else {
                throw new IllegalStateException("Unexpected result from database validation check");
            }
        } catch (Exception ex) {
            log.error("[BOOTSTRAP][FATAL] Database validation failed. Reason: {}", ex.getMessage());
            throw new RuntimeException("Final startup check failed: Database is unreachable", ex);
        }
    }

    @ConfigurationProperties(prefix = "vnova.database")
    public static class DatabaseValidationConfig {
        private boolean validationEnabled = true;

        public boolean isValidationEnabled() {
            return validationEnabled;
        }

        public void setValidationEnabled(boolean validationEnabled) {
            this.validationEnabled = validationEnabled;
        }
    }
}
