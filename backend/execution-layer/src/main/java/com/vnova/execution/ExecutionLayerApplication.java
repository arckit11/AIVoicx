package com.vnova.execution;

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

    public static void main(String[] args) {
        SpringApplication.run(ExecutionLayerApplication.class, args);
    }
}
