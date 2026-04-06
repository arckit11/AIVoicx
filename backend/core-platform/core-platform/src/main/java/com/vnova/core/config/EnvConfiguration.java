package com.vnova.core.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * Loads environment variables from .env file into System properties.
 * This ensures all Spring Boot configuration properties can access .env values.
 */
@Configuration
public class EnvConfiguration {

    @PostConstruct
    public void loadEnv() {
        Dotenv dotenv = Dotenv.configure()
                .directory(".")
                .ignoreIfMissing()
                .load();

        // Map all .env variables to System properties so Spring can access them.
        // We register both the original key and a normalized dotted variant so
        // common .env styles like VNOVA_LLM_API_KEY also bind cleanly.
        dotenv.entries().forEach(entry -> {
            System.setProperty(entry.getKey(), entry.getValue());
            System.setProperty(normalizeKey(entry.getKey()), entry.getValue());
        });
    }

    private String normalizeKey(String key) {
        return key.toLowerCase().replace('_', '.');
    }
}
