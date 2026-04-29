package com.vnova.ai;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.TimeZone;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.vnova.ai", "com.vnova.llm"})
public class AiPlatformApplication {

    private static final String DEFAULT_TIME_ZONE = "Asia/Kolkata";

    static {
        loadEnvIntoSystemProperties();
        configureDefaultTimeZone();
    }

    public static void main(String[] args) {
        SpringApplication.run(AiPlatformApplication.class, args);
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

    private static void configureDefaultTimeZone() {
        String configuredTimeZone = System.getProperty("user.timezone");
        if (configuredTimeZone == null || configuredTimeZone.isBlank()) {
            configuredTimeZone = System.getenv("TZ");
        }
        if (configuredTimeZone == null || configuredTimeZone.isBlank()) {
            configuredTimeZone = DEFAULT_TIME_ZONE;
        }

        System.setProperty("user.timezone", configuredTimeZone);
        TimeZone.setDefault(TimeZone.getTimeZone(configuredTimeZone));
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
