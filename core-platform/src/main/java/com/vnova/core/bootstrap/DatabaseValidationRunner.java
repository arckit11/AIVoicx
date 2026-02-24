package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Fail-fast database validator that runs on application startup.
 * Ensures the configured database is reachable and responding correctly
 * before the application is fully available for traffic.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5) // Run very early, but allow basic infrastructure setup
public class DatabaseValidationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseValidationRunner.class);
    private final JdbcTemplate jdbcTemplate;

    public DatabaseValidationRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("[BOOTSTRAP] Validating database connectivity...");
        try {
            // Attempt a simple connectivity check
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);

            if (result != null && result == 1) {
                log.info("[BOOTSTRAP] Database validated successfully");
            } else {
                throw new IllegalStateException("Unexpected result from database validation check");
            }
        } catch (Exception ex) {
            log.error("[BOOTSTRAP][FATAL] Database validation failed. Reason: {}", ex.getMessage());
            throw new RuntimeException("Final startup check failed: Database is unreachable", ex);
        }
    }
}
