package com.vnova.execution;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.TimeZone;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.PropertySource;

/**
 * ExecutionLayerApplication - Independent Spring Boot entry point for the Execution Layer.
 * 
 * This application can be run standalone without requiring the Core Platform.
 * It provides:
 * - Product Catalog plugins (Fake and Real implementations)
 * - Order management plugins (Fake and Real implementations)
 * - Cart management plugins (Fake and Real implementations)
 * - Plugin routing and configuration
 * 
 * The execution layer itself is NOT a REST service - it provides plugin implementations
 * that other services (like the Core Platform) consume. However, this standalone version
 * enables:
 * - Independent testing and debugging
 * - Isolated development of plugin logic
 * - Verification of deterministic behavior
 * 
 * Configuration:
 * - commerce.order-mode: FAKE (default) | REAL | SHOPIFY
 * - commerce.cart-mode: FAKE (default) | REAL | SHOPIFY
 * - commerce.product-mode: FAKE (default) | REAL | SHOPIFY
 * 
 * ✓ INDEPENDENT: No dependency on core-platform module
 * ✓ TESTABLE: Can be started and tested in isolation
 * ✓ CONFIGURABLE: Plugin mode selection via application.yml
 * ✓ DETERMINISTIC: All fake implementations produce reproducible results
 */
@SpringBootApplication
@PropertySource("classpath:application.yml")
public class ExecutionLayerApplication {

    private static final String DEFAULT_TIME_ZONE = "Asia/Kolkata";
    private static final String LEGACY_CALCUTTA_TIME_ZONE = "Asia/Calcutta";

    static {
        loadEnvIntoSystemProperties();
        configureDefaultTimeZone();
    }

    public static void main(String[] args) {
        SpringApplication.run(ExecutionLayerApplication.class, args);
    }

    private static void configureDefaultTimeZone() {
        String configuredTimeZone = System.getProperty("user.timezone");
        if (configuredTimeZone == null || configuredTimeZone.isBlank()) {
            configuredTimeZone = System.getenv("TZ");
        }
        if (configuredTimeZone == null || configuredTimeZone.isBlank()) {
            configuredTimeZone = DEFAULT_TIME_ZONE;
        }
        if (LEGACY_CALCUTTA_TIME_ZONE.equalsIgnoreCase(configuredTimeZone)) {
            configuredTimeZone = DEFAULT_TIME_ZONE;
        }

        System.setProperty("user.timezone", configuredTimeZone);
        TimeZone.setDefault(TimeZone.getTimeZone(configuredTimeZone));
    }

    private static void loadEnvIntoSystemProperties() {
        Dotenv dotenv = Dotenv.configure()
                .directory(resolveEnvDirectory())
                .ignoreIfMissing()
                .load();

        dotenv.entries().forEach(entry -> {
            System.setProperty(entry.getKey(), entry.getValue());
            System.setProperty(normalizeKey(entry.getKey()), entry.getValue());
        });
    }

    private static String normalizeKey(String key) {
        return key.toLowerCase().replace('_', '.');
    }

    private static String resolveEnvDirectory() {
        Path current = Paths.get("").toAbsolutePath();

        while (current != null) {
            if (Files.exists(current.resolve(".env"))) {
                return current.toString();
            }
            current = current.getParent();
        }

        return Paths.get("").toAbsolutePath().toString();
    }
}
