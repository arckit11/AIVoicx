package com.vnova.core.authorization;

import com.vnova.core.authorization.dto.LoginRequest;
import com.vnova.core.authorization.dto.LoginResponse;
import com.vnova.core.authorization.dto.RegisterRequest;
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

/**
 * Public authentication controller.
 *
 * <p>Endpoints under {@code /auth/**} are excluded from JWT validation
 * in {@link com.vnova.core.config.SecurityConfig}.</p>
 */
@RestController
@RequestMapping({"/auth", "/api/v1/auth"})
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Authenticates a user and returns a signed JWT token.
     *
     * <p>POST /auth/login</p>
     *
     * @param request login credentials (email + password)
     * @return 200 with JWT on success, 401 on failure
     */
    @PostMapping("/login")
    public Mono<ResponseEntity<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().isBlank()) {
            return Mono.just(ResponseEntity.badRequest().build());
        }

        return authService.authenticate(request.email(), request.password())
                .map(ResponseEntity::ok)
                .onErrorResume(Exception.class, ex -> {
                    log.warn("Login failed with unexpected error for email={}: {}", request.email(), ex.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
                })
                .defaultIfEmpty(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    /**
     * Registers a new user and returns a signed JWT token.
     *
     * <p>POST /auth/register</p>
     *
     * @param request registration details
     * @return 200 with JWT on success, 400 on failure
     */
    @PostMapping("/register")
    public Mono<ResponseEntity<LoginResponse>> register(@Valid @RequestBody RegisterRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().isBlank()) {
            return Mono.just(ResponseEntity.badRequest().build());
        }

        return authService.register(request.email(), request.phone(), request.password(), request.tenantId())
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.badRequest().build()))
                .onErrorResume(IllegalStateException.class,
                        e -> Mono.just(ResponseEntity.status(HttpStatus.CONFLICT).build()));
    }
}
