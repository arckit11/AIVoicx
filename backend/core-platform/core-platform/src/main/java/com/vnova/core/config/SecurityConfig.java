package com.vnova.core.config;

import com.vnova.core.authorization.ReactiveJwtAuthenticationWebFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Centralized security configuration for core-platform.
 *
 * <p>Responsibilities:
 * <ol>
 *   <li>Define a {@link SecurityFilterChain} with endpoint-level access rules</li>
 *   <li>Register the {@link JwtAuthenticationFilter} as the primary authentication mechanism</li>
 *   <li>Provide consistent 401/403 error responses for unauthenticated or forbidden requests</li>
 * </ol>
 *
 * <p><b>Public endpoints</b> (no token required):
 * <ul>
 *   <li>{@code /auth/**}           — login, registration</li>
 *   <li>{@code /internal/**}       — readiness checks, internal orchestration</li>
 *   <li>{@code /api/system/**}     — version / health</li>
 *   <li>{@code /actuator/**}       — Spring Boot actuators</li>
 * </ul>
 *
 * <p><b>Protected endpoints</b> (valid JWT required):
 * <ul>
 *   <li>{@code /v1/**}             — all tenant-facing APIs</li>
 *   <li>{@code /api/v1/**}         — REST resources (products, etc.)</li>
 *   <li>{@code /memory/**}         — memory-record APIs</li>
 *   <li>Everything else</li>
 * </ul>
 */
@Configuration
@EnableWebFluxSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final ReactiveJwtAuthenticationWebFilter jwtAuthenticationWebFilter;

    public SecurityConfig(ReactiveJwtAuthenticationWebFilter jwtAuthenticationWebFilter) {
        this.jwtAuthenticationWebFilter = jwtAuthenticationWebFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                // Stateless REST API — no CSRF or sessions needed
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                // No form-login or HTTP-Basic — JWT only
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)

                // ── Endpoint access rules ──────────────────────────────
                .authorizeExchange(auth -> auth
                        // Public: auth endpoints
                        .pathMatchers("/auth/**").permitAll()
                        // Public: internal health/readiness
                        .pathMatchers("/internal/**").permitAll()
                        // Public: system version
                        .pathMatchers("/api/system/**").permitAll()
                        // Public: Spring Boot actuators
                        .pathMatchers("/actuator/**").permitAll()
                        // Public: OPTIONS for CORS preflight
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Everything else requires authentication
                        .anyExchange().authenticated()
                )

                // ── Custom JWT filter before Spring's UsernamePasswordAuth ─
                .addFilterAt(jwtAuthenticationWebFilter, SecurityWebFiltersOrder.AUTHENTICATION)

                // ── Error handling ─────────────────────────────────────
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((exchange, ex) ->
                                ReactiveJwtAuthenticationWebFilter.writeJsonError(
                                        exchange.getResponse(),
                                        401,
                                        "UNAUTHORIZED",
                                        "Authentication required. Provide a valid Bearer token."))
                        .accessDeniedHandler((exchange, ex) ->
                                ReactiveJwtAuthenticationWebFilter.writeJsonError(
                                        exchange.getResponse(),
                                        403,
                                        "FORBIDDEN",
                                        "Access denied. Insufficient permissions."))
                )
                .build();
    }
}
