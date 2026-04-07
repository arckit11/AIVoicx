package com.vnova.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

import jakarta.annotation.PostConstruct;
import java.util.TimeZone;

@SpringBootApplication
<<<<<<< HEAD
@ComponentScan({ "com.vnova.core", "com.vnova.execution" })
@ConfigurationPropertiesScan({ "com.vnova.core", "com.vnova.core.bootstrap", "com.vnova.ai" })
=======
@ComponentScan({ "com.vnova.core", "com.vnova.execution", "com.voixnova.core" })
@ConfigurationPropertiesScan({ "com.vnova.core", "com.vnova.core.bootstrap", "com.voixnova.core" })
>>>>>>> dbb3a30f5ad9846c64f73c9f4dd36c9ffcdec6aa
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
