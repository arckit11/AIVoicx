package com.vnova.core.authorization;

import com.vnova.core.authorization.dto.LoginResponse;
import com.vnova.core.authorization.entity.UserCredentialEntity;
import com.vnova.core.authorization.repository.UserCredentialRepository;
import com.vnova.core.bootstrap.properties.SecurityProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private AuthService authService;
    private UserCredentialRepository repository;
    private PasswordEncoder passwordEncoder;
    private JwtUtility jwtUtility;

    @BeforeEach
    void setUp() {
        repository = mock(UserCredentialRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();

        SecurityProperties props = new SecurityProperties();
        props.setJwtSecret("test-secret-key-for-jwt-auth-minimum-256-bits!!");
        props.setTokenExpirationSeconds(3600);
        jwtUtility = new JwtUtility(props);

        authService = new AuthService(repository, passwordEncoder, jwtUtility);
    }

    @Test
    void authenticate_withValidCredentials_shouldReturnToken() {
        UserCredentialEntity user = new UserCredentialEntity();
        user.setId(UUID.randomUUID());
        user.setTenantId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setPasswordHash(passwordEncoder.encode("password123"));
        user.setRoles("USER");
        user.setCreatedAt(Instant.now());

        when(repository.findByEmail("user@example.com")).thenReturn(Mono.just(user));

        StepVerifier.create(authService.authenticate("user@example.com", "password123"))
                .assertNext(response -> {
                    assertNotNull(response.accessToken());
                    assertEquals("Bearer", response.tokenType());
                    assertEquals(3600, response.expiresIn());

                    // Verify the generated token is valid
                    String userId = jwtUtility.getUserIdFromToken(response.accessToken());
                    assertEquals(user.getId().toString(), userId);
                })
                .verifyComplete();
    }

    @Test
    void authenticate_withInvalidPassword_shouldReturnEmpty() {
        UserCredentialEntity user = new UserCredentialEntity();
        user.setId(UUID.randomUUID());
        user.setTenantId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setPasswordHash(passwordEncoder.encode("correct-password"));
        user.setRoles("USER");

        when(repository.findByEmail("user@example.com")).thenReturn(Mono.just(user));

        StepVerifier.create(authService.authenticate("user@example.com", "wrong-password"))
                .verifyComplete(); // empty = no match
    }

    @Test
    void authenticate_withUnknownEmail_shouldReturnEmpty() {
        when(repository.findByEmail("unknown@example.com")).thenReturn(Mono.empty());

        StepVerifier.create(authService.authenticate("unknown@example.com", "password123"))
                .verifyComplete(); // empty = user not found
    }
}
