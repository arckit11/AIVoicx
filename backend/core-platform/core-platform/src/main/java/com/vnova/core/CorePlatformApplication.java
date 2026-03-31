package com.vnova.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

import jakarta.annotation.PostConstruct;
import java.util.TimeZone;

@SpringBootApplication
@ComponentScan({ "com.vnova.core", "com.vnova.execution" })
@ConfigurationPropertiesScan({ "com.vnova.core", "com.vnova.core.bootstrap" })
@EnableR2dbcRepositories
public class CorePlatformApplication {

    @PostConstruct
    public void init() {
        // Set JVM timezone to UTC for standard datastore communication
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        SpringApplication.run(CorePlatformApplication.class, args);
    }

}
