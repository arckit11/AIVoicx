package com.vnova.core.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Loads environment variables from .env file into System properties.
 * This ensures all Spring Boot configuration properties can access .env values.
 */
@Configuration
public class EnvConfiguration {

    @PostConstruct
    public void loadEnv() {
        Dotenv dotenv = Dotenv.configure()
                .directory(resolveEnvDirectory())
                .ignoreIfMissing()
                .load();

        // Map all .env variables to System properties so Spring can access them.
        // Register a normalized dotted variant too so keys like VNOVA_LLM_API_KEY
        // bind cleanly to Spring configuration properties.
        dotenv.entries().forEach(entry -> {
            System.setProperty(entry.getKey(), entry.getValue());
            System.setProperty(normalizeKey(entry.getKey()), entry.getValue());
        });
    }

    private String normalizeKey(String key) {
        return key.toLowerCase().replace('_', '.');
    }

    private String resolveEnvDirectory() {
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
