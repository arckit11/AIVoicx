package com.vnova.core.authorization;

import com.vnova.core.authorization.dto.LoginRequest;
import com.vnova.core.authorization.dto.LoginResponse;
import com.vnova.core.authorization.dto.RegisterRequest;
import com.vnova.core.exception.CoreException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping({"/auth", "/api/v1/auth"})
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Mono<ResponseEntity<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().isBlank()) {
            return Mono.just(ResponseEntity.badRequest().build());
        }

        return authService.authenticate(request.email(), request.password())
                .map(ResponseEntity::ok)
                .doOnError(error -> log.error("Login failed for email={}", request.email(), error))
                .defaultIfEmpty(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    @PostMapping("/register")
    public Mono<ResponseEntity<LoginResponse>> register(@Valid @RequestBody RegisterRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().isBlank()) {
            return Mono.just(ResponseEntity.badRequest().build());
        }

        return authService.register(request.email(), request.phone(), request.password(), request.tenantId())
                .map(ResponseEntity::ok)
                .doOnError(error -> log.error("Registration failed for email={}", request.email(), error))
                .onErrorResume(CoreException.class, e -> {
                    log.warn("Registration rejected for email={} status={} message={}",
                            request.email(), e.getStatus(), e.getMessage());
                    return Mono.just(ResponseEntity.status(e.getStatus()).build());
                })
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.badRequest().build()))
                .onErrorResume(IllegalStateException.class,
                        e -> Mono.just(ResponseEntity.status(HttpStatus.CONFLICT).build()))
                .onErrorResume(e -> Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()));
    }
}
