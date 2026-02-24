package com.vnova.core;

import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.config.CorePlatformProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.vnova.core.config.SessionProperties;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({ CorePlatformProperties.class, PlatformProperties.class, SessionProperties.class })
public class CorePlatformApplication {

    private static final Logger log = LoggerFactory.getLogger(CorePlatformApplication.class);

    public static void main(String[] args) {
        log.info("[BOOT] Core Platform starting...");
        try {
            SpringApplication.run(CorePlatformApplication.class, args);
        } catch (Exception ex) {
            log.error("[BOOT][FATAL] Startup failed — terminating. Reason={}", ex.getMessage());
            System.exit(1);
        }
    }
}
