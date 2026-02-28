package com.vnova.core.config;

import com.vnova.core.authorization.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Reactive security configuration for core-platform.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                // ✅ ENFORCE HTTPS - Redirect HTTP to HTTPS
                .requiresChannel(channel ->
                        channel.anyExchange().requiresSecure())
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                // ✅ ADD SECURITY HEADERS
                .headers(headers -> headers
                        .contentSecurityPolicy("script-src 'self'")
                        .and()
                        .xssProtection()
                        .and()
                        .frameOptions().deny())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/api/v1/health/**", "/api/v1/readiness/**", "/api/system/version",
                                "/api/system/status")
                        .permitAll()
                        .anyExchange().authenticated())
                .addFilterAt(jwtAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }
}
