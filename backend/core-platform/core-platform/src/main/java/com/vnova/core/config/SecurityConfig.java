package com.vnova.core.config;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import com.vnova.core.authorization.JwtAuthenticationFilter;

import reactor.core.publisher.Mono;

/**
 * Centralized WebFlux security configuration for core-platform.
 */
@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration corsConfig = new CorsConfiguration();
        corsConfig.setAllowedOrigins(Arrays.asList(
            "http://localhost:5173",
            "http://localhost:5174",
            "http://localhost:5175",
            "http://localhost:5176",
            "http://localhost:5177",
            "http://localhost:3000",
            "http://localhost:8080",
            "http://localhost:8081"
        ));
        corsConfig.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        corsConfig.setAllowedHeaders(Arrays.asList("*"));
        corsConfig.setAllowCredentials(true);
        corsConfig.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);
        return source;
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http, CorsConfigurationSource corsConfigurationSource) {
        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                
                // ── Endpoint access rules ──────────────────────────────
                .authorizeExchange(exchanges -> exchanges
                        // Public: auth endpoints
                        .pathMatchers("/auth/**").permitAll()
                        .pathMatchers("/api/v1/auth/**").permitAll()
                        // Public: product catalog
                        .pathMatchers(HttpMethod.GET, "/api/v1/products/**").permitAll()
                        // Public: order tracking
                        .pathMatchers("/api/fake-orders/**").permitAll()
                        // Public: health/readiness
                        .pathMatchers("/health", "/internal/**").permitAll()
                        // Public: system version
                        .pathMatchers("/api/system/**").permitAll()
                        // Public: session creation & metadata
                        .pathMatchers("/v1/sessions/**").permitAll()
                        // Public: plugins
                        .pathMatchers("/v1/plugins/**").permitAll()
                        // Public: voice processing
                        .pathMatchers("/v1/voice/**").permitAll()
                        // Public: Spring Boot actuators
                        .pathMatchers("/actuator/**").permitAll()
                        // Public: OPTIONS for CORS preflights
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        
<<<<<<< HEAD
                        // Everything else requires authentication (including /v1/turns)
=======
                        // TEST: temporary public turn endpoint for debugging
                        .pathMatchers(HttpMethod.POST, "/v1/turns/test-public").permitAll()
                        
                        // SSE stream endpoint: public (EventSource cannot send custom headers)
                        .pathMatchers(HttpMethod.GET, "/v1/turns/*/stream").permitAll()
                        
                        // Everything else requires authentication (including /v1/sessions, /v1/turns POST)
>>>>>>> acf23970f9e98c197cb1c821674e7b09b2c43b4c
                        .anyExchange().authenticated()
                )

                // ── Custom JWT filter ──────────────────────────────────
                .addFilterAt(jwtAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)

                // ── Error handling ─────────────────────────────────────
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint((exchange, e) -> {
                            exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
                            exchange.getResponse().getHeaders().setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
                            byte[] bytes = "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"UNAUTHORIZED\",\"message\":\"Authentication required. Provide a valid Bearer token.\"}}".getBytes(StandardCharsets.UTF_8);
                            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
                        })
                        .accessDeniedHandler((exchange, e) -> {
                            exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.FORBIDDEN);
                            exchange.getResponse().getHeaders().setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
                            byte[] bytes = "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"FORBIDDEN\",\"message\":\"Access denied. Insufficient permissions.\"}}".getBytes(StandardCharsets.UTF_8);
                            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
                        })
                )
                .build();
    }
}
