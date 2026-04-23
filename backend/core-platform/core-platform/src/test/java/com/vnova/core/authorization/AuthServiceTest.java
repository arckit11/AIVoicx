package com.vnova.core.authorization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.vnova.core.authorization.dto.LoginResponse;
import com.vnova.core.authorization.entity.UserCredentialEntity;
import com.vnova.core.authorization.repository.UserCredentialRepository;
import com.vnova.core.bootstrap.properties.SecurityProperties;

import reactor.core.publisher.Mono;

class AuthServiceTest {

    @Test
    void registerInsertsUserCredentialAndReturnsBearerToken() {
        UserCredentialRepository repository = mock(UserCredentialRepository.class);
        R2dbcEntityTemplate template = mock(R2dbcEntityTemplate.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        SecurityProperties securityProperties = new SecurityProperties();
        securityProperties.setJwtSecret("dev-secret-key-12345678901234567890");
        securityProperties.setTokenExpirationSeconds(3600);
        JwtUtility jwtUtility = new JwtUtility(securityProperties);
        AuthService authService = new AuthService(repository, template, passwordEncoder, jwtUtility);

        @SuppressWarnings("unchecked")
        org.springframework.data.r2dbc.core.ReactiveInsertOperation.ReactiveInsert<UserCredentialEntity> insertSpec =
                mock(org.springframework.data.r2dbc.core.ReactiveInsertOperation.ReactiveInsert.class);

        when(passwordEncoder.encode("Pass@123")).thenReturn("encoded-password");
        when(repository.findByEmailIgnoreCase("register-test@example.com")).thenReturn(Mono.empty());
        when(template.insert(UserCredentialEntity.class)).thenReturn(insertSpec);
        when(insertSpec.using(any(UserCredentialEntity.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        LoginResponse response = authService.register(
                "register-test@example.com",
                "9999999999",
                "Pass@123",
                "00000000-0000-0000-0000-000000000000")
                .block();

        ArgumentCaptor<UserCredentialEntity> captor = ArgumentCaptor.forClass(UserCredentialEntity.class);
        Mockito.verify(insertSpec).using(captor.capture());

        UserCredentialEntity insertedEntity = captor.getValue();
        assertNotNull(insertedEntity.getId());
        assertEquals("register-test@example.com", insertedEntity.getEmail());
        assertEquals("USER", insertedEntity.getRoles());
        assertNotNull(response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600, response.expiresIn());
        assertFalse(response.accessToken().isBlank());
        assertTrue(insertedEntity.getTenantId().toString().equals("00000000-0000-0000-0000-000000000000"));
    }
}
