package com.vnova.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
<<<<<<< HEAD
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
=======
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
>>>>>>> 1b4c04cf6278c70ff5be3dd147fb49558fa5f2d8

import java.util.List;

/**
 * Browser CORS configuration for local frontend development.
 */
@Configuration
public class CorsConfig {

    @Bean
<<<<<<< HEAD
    public UrlBasedCorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Allowed frontend origins (Vite dev-server ports)
        config.setAllowedOrigins(Arrays.asList(
=======
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
>>>>>>> 1b4c04cf6278c70ff5be3dd147fb49558fa5f2d8
                "http://localhost:5173",
                "http://localhost:5174",
                "http://localhost:5175",
                "http://localhost:5176",
<<<<<<< HEAD
                "http://localhost:8081", // Allow self for testing
                "http://localhost:3000",
                "http://localhost:8080"
=======
                "http://localhost:3000"
>>>>>>> 1b4c04cf6278c70ff5be3dd147fb49558fa5f2d8
        ));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Correlation-ID", "X-Session-ID"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
<<<<<<< HEAD
        // Apply to ALL endpoints
        source.registerCorsConfiguration("/**", config);

        return source;
    }

    @Bean
    public CorsWebFilter corsFilter(UrlBasedCorsConfigurationSource source) {
        return new CorsWebFilter(source);
=======
        source.registerCorsConfiguration("/**", configuration);
        return source;
>>>>>>> 1b4c04cf6278c70ff5be3dd147fb49558fa5f2d8
    }
}
