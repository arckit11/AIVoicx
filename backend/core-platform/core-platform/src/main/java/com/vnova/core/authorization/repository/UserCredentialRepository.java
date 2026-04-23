package com.vnova.core.authorization.repository;

import com.vnova.core.authorization.entity.UserCredentialEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for user credential lookups.
 */
@Repository
public interface UserCredentialRepository extends R2dbcRepository<UserCredentialEntity, UUID> {

    /**
     * Finds a user credential by email address.
     */
    Mono<UserCredentialEntity> findByEmail(String email);

    /**
     * Finds a user credential by email address without case sensitivity.
     */
    Mono<UserCredentialEntity> findByEmailIgnoreCase(String email);
}
