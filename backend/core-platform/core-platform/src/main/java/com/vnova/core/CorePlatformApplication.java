package com.vnova.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

import jakarta.annotation.PostConstruct;
import java.util.TimeZone;

<<<<<<< HEAD
@SpringBootApplication
@ComponentScan(basePackages = { "com.vnova.core", "com.vnova.execution" })
@ConfigurationPropertiesScan({ "com.vnova.core", "com.vnova.core.bootstrap", "com.vnova.ai" })
@EnableR2dbcRepositories
public class CorePlatformApplication {
=======
@SpringBootApplication
@ComponentScan({
        "com.vnova.core",
        "com.vnova.execution",
        "com.voixnova.core"
})
@ConfigurationPropertiesScan({
        "com.vnova.core",
        "com.vnova.core.bootstrap",
        "com.vnova.ai",
        "com.voixnova.core"
})
@EnableR2dbcRepositories
public class CorePlatformApplication {
>>>>>>> 1b4c04cf6278c70ff5be3dd147fb49558fa5f2d8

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
