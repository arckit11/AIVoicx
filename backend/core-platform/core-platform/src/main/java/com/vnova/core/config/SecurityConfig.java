package com.vnova.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.vnova.core.authorization.JwtAuthenticationFilter;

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
@EnableWebSecurity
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
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Stateless REST API — no CSRF or sessions needed
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // No form-login or HTTP-Basic — JWT only
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())

                // ── Endpoint access rules ──────────────────────────────
                .authorizeHttpRequests(auth -> auth
                        // Public: auth endpoints
                        .requestMatchers("/auth/**").permitAll()
                    // Public: demo storefront endpoints
                    .requestMatchers("/api/v1/products/**").permitAll()
                    .requestMatchers("/api/fake-orders/**").permitAll()
                        // Public: internal health/readiness
                        .requestMatchers("/internal/**").permitAll()
                        // Public: system version
                        .requestMatchers("/api/system/**").permitAll()
                        // Public: Spring Boot actuators
                        .requestMatchers("/actuator/**").permitAll()
                        // Public: OPTIONS for CORS preflight
                        .requestMatchers(HttpMethod.OPTIONS).permitAll()
                        // Everything else requires authentication
                        .anyRequest().authenticated()
                )

                // ── Custom JWT filter before Spring's UsernamePasswordAuth ─
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)

                // ── Error handling ─────────────────────────────────────
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(401);
                            response.setContentType("application/json");
                            response.getWriter().write(
                                    "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"UNAUTHORIZED\",\"message\":\"Authentication required. Provide a valid Bearer token.\"}}"
                            );
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(403);
                            response.setContentType("application/json");
                            response.getWriter().write(
                                    "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"FORBIDDEN\",\"message\":\"Access denied. Insufficient permissions.\"}}"
                            );
                        })
                );

        return http.build();
    }
}
