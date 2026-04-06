package com.vnova.core.authorization.dto;

/**
 * Login request payload.
 *
 * @param email    user's email address
 * @param password plaintext password
 */
public record LoginRequest(
        String email,
        String password
) {
}
