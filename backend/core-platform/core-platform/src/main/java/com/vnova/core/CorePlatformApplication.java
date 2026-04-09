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
@ComponentScan(
    basePackages = { "com.vnova.core", "com.vnova.execution" },
    excludeFilters = {
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = com.vnova.execution.ExecutionLayerApplication.class),
        // Core Platform reuses execution-layer services and plugins, but must not
        // register execution-layer HTTP endpoints into its own web application.
        @ComponentScan.Filter(
            type = FilterType.REGEX,
            pattern = "com\\.vnova\\.execution\\..*Controller"),
        @ComponentScan.Filter(
            type = FilterType.REGEX,
            pattern = "com\\.vnova\\.execution\\..*Advice"),
        @ComponentScan.Filter(
            type = FilterType.REGEX,
            pattern = "com\\.vnova\\.execution\\..*ExceptionHandler")
    })
@ConfigurationPropertiesScan({ "com.vnova.core", "com.vnova.core.bootstrap", "com.vnova.ai" })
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
