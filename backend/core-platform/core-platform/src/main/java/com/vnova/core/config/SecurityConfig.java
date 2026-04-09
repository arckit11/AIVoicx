package com.vnova.core.config;

import com.vnova.core.authorization.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Centralized servlet security configuration for core-platform.
 */
@Configuration
@EnableWebSecurity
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
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
<<<<<<< HEAD
                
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
=======
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/**").permitAll()
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/internal/**").permitAll()
                        .requestMatchers("/api/system/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/**").permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, ex) ->
                                JwtAuthenticationFilter.writeJsonError(
                                        response,
                                        401,
                                        "UNAUTHORIZED",
                                        "Authentication required. Provide a valid Bearer token."))
                        .accessDeniedHandler((request, response, ex) ->
                                JwtAuthenticationFilter.writeJsonError(
                                        response,
                                        403,
                                        "FORBIDDEN",
                                        "Access denied. Insufficient permissions.")))
>>>>>>> 1b4c04cf6278c70ff5be3dd147fb49558fa5f2d8
                .build();
    }
}
