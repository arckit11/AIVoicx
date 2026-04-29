package com.vnova.core.authorization;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;

import com.vnova.core.authorization.dto.LoginResponse;
import com.vnova.core.authorization.entity.UserCredentialEntity;
import com.vnova.core.authorization.repository.UserCredentialRepository;
import com.vnova.core.exception.CoreException;
import com.vnova.core.exception.ErrorCodes;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtility jwtUtility;
    private final R2dbcEntityTemplate r2dbcEntityTemplate;

    public AuthService(
            UserCredentialRepository userCredentialRepository,
            PasswordEncoder passwordEncoder,
            JwtUtility jwtUtility,
            R2dbcEntityTemplate r2dbcEntityTemplate) {
        this.userCredentialRepository = userCredentialRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtility = jwtUtility;
        this.r2dbcEntityTemplate = r2dbcEntityTemplate;
    }

    public Mono<LoginResponse> authenticate(String email, String password) {
        String normalizedEmail = normalizeEmailForLookup(email);
        if (normalizedEmail == null || password == null || password.isBlank()) {
            return Mono.empty();
        }

        return userCredentialRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(this::isActiveUser)
                .filter(this::hasValidIdentity)
                .filter(user -> isPasswordMatch(user, password))
                .flatMap(this::safeLoginResponse);
    }

    public Mono<LoginResponse> register(String email, String phone, String password, String tenantId) {
        String normalizedEmail = normalizeEmailForRegistration(email);
        if (password == null || password.length() < 8) {
            throw new CoreException(
                    ErrorCodes.VALIDATION_FAILED,
                    "Password must be at least 8 characters.",
                    HttpStatus.BAD_REQUEST);
        }

        UUID resolvedTenantId = resolveTenantId(tenantId);

        UserCredentialEntity entity = new UserCredentialEntity();
        entity.setId(UUID.randomUUID());
        entity.setTenantId(resolvedTenantId);
        entity.setEmail(normalizedEmail);
        entity.setPhone(normalizePhone(phone));
        entity.setPasswordHash(passwordEncoder.encode(password));
        entity.setRoles("USER");
        entity.setStatus("ACTIVE");
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());

        return userCredentialRepository.findByEmailIgnoreCase(normalizedEmail)
                .hasElement()
                .flatMap(userExists -> {
                    if (userExists) {
                        return Mono.error(new CoreException(
                                ErrorCodes.USER_ALREADY_EXISTS,
                                "An account with this email already exists.",
                                HttpStatus.CONFLICT));
                    }

                    return r2dbcEntityTemplate.insert(UserCredentialEntity.class)
                            .using(entity)
                            .flatMap(this::safeLoginResponse);
                });
    }

    private Mono<LoginResponse> safeLoginResponse(UserCredentialEntity user) {
        try {
            return Mono.just(toLoginResponse(user));
        } catch (RuntimeException ex) {
            log.warn("Failed to build login response for email={} userId={} tenantId={}: {}",
                    user.getEmail(), user.getId(), user.getTenantId(), ex.getMessage());
            return Mono.empty();
        }
    }

    private LoginResponse toLoginResponse(UserCredentialEntity user) {
        String token = jwtUtility.generateToken(
                user.getId().toString(),
                user.getTenantId().toString(),
                user.getEmail(),
                user.getRolesList());

        log.info("[userId={} tenantId={}] Authentication successful for {}",
                user.getId(), user.getTenantId(), user.getEmail());

        return LoginResponse.bearer(token, jwtUtility.getTokenExpirationSeconds());
    }

    private String normalizeEmailForLookup(String email) {
        if (email == null) {
            return null;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return normalized.isBlank() ? null : normalized;
    }

    private String normalizeEmailForRegistration(String email) {
        String normalized = normalizeEmailForLookup(email);
        if (normalized == null) {
            throw new CoreException(
                    ErrorCodes.VALIDATION_FAILED,
                    "Email must not be blank.",
                    HttpStatus.BAD_REQUEST);
        }
        return normalized;
    }

    private String normalizePhone(String phone) {
        if (phone == null) {
            return null;
        }
        String normalized = phone.trim();
        return normalized.isBlank() ? null : normalized;
    }

    private UUID resolveTenantId(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return UUID.fromString("00000000-0000-0000-0000-000000000000");
        }
        try {
            return UUID.fromString(tenantId.trim());
        } catch (IllegalArgumentException ex) {
            throw new CoreException(
                    ErrorCodes.VALIDATION_FAILED,
                    "tenantId must be a valid UUID.",
                    HttpStatus.BAD_REQUEST,
                    ex);
        }
    }

    private boolean isActiveUser(UserCredentialEntity user) {
        return user.getStatus() == null || "ACTIVE".equalsIgnoreCase(user.getStatus());
    }

    private boolean hasValidIdentity(UserCredentialEntity user) {
        boolean valid = user.getId() != null
                && user.getTenantId() != null
                && normalizeEmailForLookup(user.getEmail()) != null;

        if (!valid) {
            log.warn("Skipping malformed auth record for email={} userId={} tenantId={}",
                    user.getEmail(), user.getId(), user.getTenantId());
        }

        return valid;
    }

    private boolean isPasswordMatch(UserCredentialEntity user, String password) {
        try {
            String passwordHash = user.getPasswordHash();
            if (passwordHash == null || passwordHash.isBlank()) {
                log.warn("Skipping auth record with missing password hash for email={} userId={}",
                        user.getEmail(), user.getId());
                return false;
            }
            return passwordEncoder.matches(password, passwordHash);
        } catch (RuntimeException ex) {
            log.warn("Skipping auth record with invalid password hash for email={} userId={}: {}",
                    user.getEmail(), user.getId(), ex.getMessage());
            return false;
        }
    }
}
