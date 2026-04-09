package com.vnova.core.config;

import java.nio.charset.StandardCharsets;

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

import com.vnova.core.authorization.JwtAuthenticationFilter;

import reactor.core.publisher.Mono;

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
                .cors(cors -> {})
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/auth").permitAll()
                        .pathMatchers("/auth/**").permitAll()
                        .pathMatchers("/api/v1/auth").permitAll()
                        .pathMatchers("/api/v1/auth/**").permitAll()
                        .pathMatchers("/internal/**").permitAll()
                        .pathMatchers("/api/system/**").permitAll()
                        .pathMatchers("/health").permitAll()
                        .pathMatchers("/v1/sessions/**").permitAll()
                        .pathMatchers("/v1/plugins/**").permitAll()
                        .pathMatchers("/api/fake-orders/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/v1/products").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/v1/products/**").permitAll()
                        .pathMatchers("/actuator/**").permitAll()
                        .anyExchange().authenticated())
                .addFilterAt(jwtAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint((exchange, e) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                            byte[] bytes = "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"UNAUTHORIZED\",\"message\":\"Authentication required. Provide a valid Bearer token.\"}}"
                                    .getBytes(StandardCharsets.UTF_8);
                            return exchange.getResponse()
                                    .writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
                        })
                        .accessDeniedHandler((exchange, e) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                            byte[] bytes = "{\"status\":\"ERROR\",\"error\":{\"errorCode\":\"FORBIDDEN\",\"message\":\"Access denied. Insufficient permissions.\"}}"
                                    .getBytes(StandardCharsets.UTF_8);
                            return exchange.getResponse()
                                    .writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
                        }))
                .build();
    }
}
