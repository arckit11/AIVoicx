package com.vnova.core.config;

import com.vnova.core.authorization.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * Centralized WebFlux security configuration for core-platform.
 */
@Configuration
@EnableWebFluxSecurity
@EnableMethodSecurity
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
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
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
                        
                        // Everything else requires authentication
                        .anyExchange().authenticated()
                )
                .cors(Customizer.withDefaults())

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
