package com.vnova.core.config;

import java.util.Arrays;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
<<<<<<< HEAD

import java.util.Arrays;
import java.util.List;

/**
 * Browser CORS configuration for local frontend development.
=======

/**
 * Global CORS configuration for the core-platform (WebFlux/Reactive).
 *
 * <p>Allows the Vite dev-server frontend (localhost:5173–5176) and
 * any other local dev origins to make cross-origin requests to all
 * backend endpoints.</p>
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
 */
@Configuration
public class CorsConfig {

<<<<<<< HEAD
    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource() {
=======
    @Bean(name = "corePlatformCorsWebFilter")
    public CorsWebFilter corsWebFilter() {
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
        CorsConfiguration config = new CorsConfiguration();

        // Allowed frontend origins (Vite dev-server ports)
        config.setAllowedOrigins(Arrays.asList(
                "http://localhost:5173",
                "http://localhost:5174",
                "http://localhost:5175",
                "http://localhost:5176",
                "http://localhost:8081", // Allow self for testing
                "http://localhost:3000",
                "http://localhost:8080"
        ));
<<<<<<< HEAD
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Correlation-ID", "X-Session-ID"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(false);
=======

        // Allow all standard HTTP methods
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        // Allow specific headers (Authorization, Content-Type, X-Correlation-ID, etc.)
        config.setAllowedHeaders(Arrays.asList(
                "*"
        ));

        // Allow credentials (cookies, Authorization header)
        config.setAllowCredentials(true);

        // Cache preflight response for 1 hour
        config.setMaxAge(3600L);
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // Apply to ALL endpoints
        source.registerCorsConfiguration("/**", config);

<<<<<<< HEAD
        return source;
    }

    @Bean
    public CorsWebFilter corsFilter(UrlBasedCorsConfigurationSource source) {
=======
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
        return new CorsWebFilter(source);
    }
}
