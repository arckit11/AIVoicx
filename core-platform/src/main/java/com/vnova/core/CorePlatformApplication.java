package com.vnova.core;

import com.vnova.core.bootstrap.properties.MemoryProperties;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.bootstrap.properties.RestClientProperties;
import com.vnova.core.config.CorePlatformProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
        CorePlatformProperties.class,
        PlatformProperties.class,
        RestClientProperties.class,
        MemoryProperties.class,
        com.vnova.core.config.PlatformProperties.class
})
public class CorePlatformApplication {

    private static final Logger log = LoggerFactory.getLogger(CorePlatformApplication.class);

    public static void main(String[] args) {
        log.info("[BOOT] Core Platform starting...");
        SpringApplication.run(CorePlatformApplication.class, args);
    }
}
