package com.vnova.core.authorization;

import com.vnova.core.authorization.dto.LoginResponse;
import com.vnova.core.authorization.entity.UserCredentialEntity;
import com.vnova.core.authorization.repository.UserCredentialRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Authentication service responsible for:
 * <ul>
 *   <li>Verifying user credentials against the database</li>
 *   <li>Generating signed JWT tokens on successful authentication</li>
 * </ul>
 *
 * <p>The AI layer must never perform authentication checks.
 * Authentication is completed here before the AI pipeline is invoked.</p>
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserCredentialRepository userCredentialRepository;
    private final R2dbcEntityTemplate r2dbcEntityTemplate;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtility jwtUtility;

    public AuthService(UserCredentialRepository userCredentialRepository,
                       R2dbcEntityTemplate r2dbcEntityTemplate,
                       PasswordEncoder passwordEncoder,
                       JwtUtility jwtUtility) {
        this.userCredentialRepository = userCredentialRepository;
        this.r2dbcEntityTemplate = r2dbcEntityTemplate;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtility = jwtUtility;
    }

    /**
     * Authenticates a user by email and password.
     *
     * @param email    user's email
     * @param password plaintext password
     * @return a Mono containing the LoginResponse with JWT, or empty if authentication fails
     */
    public Mono<LoginResponse> authenticate(String email, String password) {
        String normalizedEmail = normalizeEmail(email);

        if (normalizedEmail == null || password == null || password.isBlank()) {
            return Mono.empty();
        }

        return userCredentialRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(this::isActiveUser)
                .filter(this::hasValidIdentity)
                .filter(user -> isPasswordMatch(user, password))
                .flatMap(this::safeLoginResponse);
    }

    /**
     * Registers a new user, saves them to the database, and returns a JWT token.
     *
     * @param email    user's email
     * @param phone    user's phone
     * @param password plaintext password
     * @param tenantId tenant identifier
     * @return a Mono containing the LoginResponse with JWT
     */
    public Mono<LoginResponse> register(String email, String phone, String password, String tenantId) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail == null) {
            return Mono.error(new IllegalArgumentException("A valid email address is required."));
        }
        if (password == null || password.length() < 8) {
            return Mono.error(new IllegalArgumentException("Password must be at least 8 characters."));
        }

        // Enforce a default tenant ID if none provided.
        // In a real multi-tenant system, this would be derived from context or admin assignment.
        UUID resolvedTenantId = (tenantId == null || tenantId.isBlank())
                ? UUID.fromString("00000000-0000-0000-0000-000000000000")
                : UUID.fromString(tenantId);

        UserCredentialEntity entity = new UserCredentialEntity();
        entity.setId(UUID.randomUUID());
        entity.setTenantId(resolvedTenantId);
        entity.setEmail(normalizedEmail);
        entity.setPhone(normalizePhone(phone));
        entity.setPasswordHash(passwordEncoder.encode(password));
        entity.setRoles("USER"); // Default role
        entity.setStatus("ACTIVE");
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());

        return userCredentialRepository.findByEmailIgnoreCase(normalizedEmail)
                .hasElement()
                .flatMap(userExists -> {
                    if (userExists) {
                        return Mono.error(new IllegalStateException("A user with this email already exists."));
                    }

                    return r2dbcEntityTemplate.insert(UserCredentialEntity.class)
                            .using(entity)
                            .map(this::toLoginResponse);
                });
    }

    private LoginResponse toLoginResponse(UserCredentialEntity user) {
        String token = jwtUtility.generateToken(
                user.getId().toString(),
                user.getTenantId().toString(),
                user.getEmail(),
                user.getRolesList()
        );

        log.info("[userId={} tenantId={}] Authentication successful for {}",
                user.getId(), user.getTenantId(), user.getEmail());

        return LoginResponse.bearer(token, jwtUtility.getTokenExpirationSeconds());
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

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }

        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return normalized.isBlank() ? null : normalized;
    }

    private String normalizePhone(String phone) {
        if (phone == null) {
            return null;
        }

        String normalized = phone.trim();
        return normalized.isBlank() ? null : normalized;
    }

    private boolean isActiveUser(UserCredentialEntity user) {
        return user.getStatus() == null || "ACTIVE".equalsIgnoreCase(user.getStatus());
    }

    private boolean hasValidIdentity(UserCredentialEntity user) {
        boolean valid = user.getId() != null
                && user.getTenantId() != null
                && normalizeEmail(user.getEmail()) != null;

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
