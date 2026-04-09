package com.vnova.core.config;

import com.vnova.core.authorization.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * Centralized REACTIVE security configuration for core-platform.
 *
 * <p>Responsibilities:
 * <ol>
 *   <li>Define a {@link SecurityWebFilterChain} with non-blocking access rules</li>
 *   <li>Register the {@link JwtAuthenticationFilter} as the primary authentication mechanism</li>
 *   <li>Provide consistent reactive error responses</li>
 * </ol>
 */
@Configuration
@EnableWebFluxSecurity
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
                // Disable CSRF for stateless REST API
                .csrf(csrf -> csrf.disable())
                // No form-login or HTTP-Basic — JWT only
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                
                // ── Endpoint access rules ──────────────────────────────
                .authorizeExchange(exchanges -> exchanges
                        // Public: auth endpoints
                        .pathMatchers("/auth/**").permitAll()
                        // Public: product catalog (Restored for storefront browsing)
                        .pathMatchers("/api/v1/products/**").permitAll()
                        // Public: order tracking (Restored for guest checkout)
                        .pathMatchers("/api/fake-orders/**").permitAll()
                        // Public: health/readiness (WebFlux convention /health)
                        .pathMatchers("/health", "/internal/**").permitAll()
                        // Public: session creation & metadata (Wildcarded for robustness)
                        .pathMatchers("/v1/sessions/**").permitAll()
                        // Public: plugins (Wildcarded for robustness)
                        .pathMatchers("/v1/plugins/**").permitAll()
                        // Public: voice processing (Permitted for always-on AI experience)
                        .pathMatchers("/v1/voice/**").permitAll()
                        // Public: Spring Boot actuators
                        .pathMatchers("/actuator/**").permitAll()
                        // Public: OPTIONS for CORS preflights
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        
                        // Everything else requires authentication
                        .anyExchange().authenticated()
                )
                .cors(org.springframework.security.config.Customizer.withDefaults())

                // ── Custom JWT filter ──────────────────────────────────
                .addFilterAt(jwtAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)

                // ── Error handling ─────────────────────────────────────
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint((exchange, e) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                            byte[] bytes = "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"UNAUTHORIZED\",\"message\":\"Authentication required. Provide a valid Bearer token.\"}}".getBytes(StandardCharsets.UTF_8);
                            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
                        })
                        .accessDeniedHandler((exchange, e) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                            byte[] bytes = "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"FORBIDDEN\",\"message\":\"Access denied. Insufficient permissions.\"}}".getBytes(StandardCharsets.UTF_8);
                            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
                        })
                )
                .build();
    }
}
