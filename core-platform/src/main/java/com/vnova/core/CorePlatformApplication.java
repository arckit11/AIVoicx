package com.vnova.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableScheduling
@EnableAsync
@ConfigurationPropertiesScan
public class CorePlatformApplication {

    private static final Logger log = LoggerFactory.getLogger(CorePlatformApplication.class);

    public static void main(String[] args) {
        log.info("[BOOT] Core Platform starting...");
        SpringApplication.run(CorePlatformApplication.class, args);
    }
}
