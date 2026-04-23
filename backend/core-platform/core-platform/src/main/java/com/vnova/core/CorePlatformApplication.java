package com.vnova.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.TimeZone;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

import jakarta.annotation.PostConstruct;

@SpringBootApplication
@ComponentScan(
    basePackages = { "com.vnova.core", "com.vnova.execution" },
    excludeFilters = {
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = com.vnova.execution.commerce.exception.ExecutionGlobalExceptionHandler.class),
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = com.vnova.execution.ExecutionLayerApplication.class),
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = com.vnova.core.config.CorsConfig.class)
    })
@ConfigurationPropertiesScan({ "com.vnova.core", "com.vnova.core.bootstrap", "com.vnova.ai" })
@EnableR2dbcRepositories
public class CorePlatformApplication {

    static {
        // Flyway/JDBC connects during Spring bootstrap, so timezone must be set
        // and .env values must be loaded before the application context starts
        // creating datasource beans.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        loadEnvIntoSystemProperties();
    }

    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        SpringApplication.run(CorePlatformApplication.class, args);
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
