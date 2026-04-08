package com.vnova.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

import jakarta.annotation.PostConstruct;
import java.util.TimeZone;

@SpringBootApplication
<<<<<<< HEAD
@ComponentScan(
    basePackages = { "com.vnova.core", "com.vnova.execution" },
    excludeFilters = {
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = com.vnova.execution.commerce.exception.GlobalExceptionHandler.class),
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = com.vnova.execution.ExecutionLayerApplication.class)
    })
@ConfigurationPropertiesScan({ "com.vnova.core", "com.vnova.core.bootstrap", "com.vnova.ai" })
=======
@ComponentScan({ "com.vnova.core", "com.vnova.execution", "com.voixnova.core" })
@ConfigurationPropertiesScan({ "com.vnova.core", "com.vnova.core.bootstrap", "com.vnova.ai", "com.voixnova.core" })
>>>>>>> arckit
@EnableR2dbcRepositories
public class CorePlatformApplication {

    static {
        // Flyway/JDBC connects during Spring bootstrap, so timezone must be set
        // before the application context starts creating datasource beans.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        SpringApplication.run(CorePlatformApplication.class, args);
    }

}
