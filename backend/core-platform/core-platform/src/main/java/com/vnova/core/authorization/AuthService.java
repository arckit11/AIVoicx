package com.vnova.core.authorization;

import com.vnova.core.authorization.dto.LoginResponse;
import com.vnova.core.authorization.entity.UserCredentialEntity;
import com.vnova.core.authorization.repository.UserCredentialRepository;
import com.vnova.core.exception.CoreException;
import com.vnova.core.exception.ErrorCodes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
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
    private final PasswordEncoder passwordEncoder;
    private final JwtUtility jwtUtility;

    public AuthService(UserCredentialRepository userCredentialRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtility jwtUtility) {
        this.userCredentialRepository = userCredentialRepository;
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

        return userCredentialRepository.findByEmail(normalizedEmail)
                .filter(user -> passwordEncoder.matches(password, user.getPasswordHash()))
                .map(user -> {
                    String token = jwtUtility.generateToken(
                            user.getId().toString(),
                            user.getTenantId().toString(),
                            user.getEmail(),
                            user.getRolesList()
                    );

                    log.info("[userId={} tenantId={}] Login successful for {}",
                            user.getId(), user.getTenantId(), user.getEmail());

                    return LoginResponse.bearer(token, jwtUtility.getTokenExpirationSeconds());
                });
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
        UUID resolvedTenantId = resolveTenantId(tenantId);

        return userCredentialRepository.findByEmail(normalizedEmail)
                .flatMap(existingUser -> Mono.<LoginResponse>error(new CoreException(
                        ErrorCodes.USER_ALREADY_EXISTS,
                        "An account with this email already exists.",
                        HttpStatus.CONFLICT)))
                .switchIfEmpty(Mono.defer(() -> {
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

                    return userCredentialRepository.save(entity)
                            .map(savedUser -> {
                                String token = jwtUtility.generateToken(
                                        savedUser.getId().toString(),
                                        savedUser.getTenantId().toString(),
                                        savedUser.getEmail(),
                                        savedUser.getRolesList()
                                );

                                log.info("[userId={} tenantId={}] Registration successful for {}",
                                        savedUser.getId(), savedUser.getTenantId(), savedUser.getEmail());

                                return LoginResponse.bearer(token, jwtUtility.getTokenExpirationSeconds());
                            });
                }));
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new CoreException(
                    ErrorCodes.VALIDATION_FAILED,
                    "Email must not be blank.",
                    HttpStatus.BAD_REQUEST);
        }
        return email.trim().toLowerCase();
    }

    private String normalizePhone(String phone) {
        return (phone == null || phone.isBlank()) ? null : phone.trim();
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
}
