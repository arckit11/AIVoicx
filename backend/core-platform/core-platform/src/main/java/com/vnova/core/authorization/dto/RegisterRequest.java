package com.vnova.core.authorization.dto;

/**
 * Registration request payload.
 *
 * @param email     user's email address
 * @param phone     user's phone number
 * @param password  plaintext password
 * @param tenantId  tenant identifier (optional, defaults to system default)
 */
public record RegisterRequest(
        String email,
        String phone,
        String password,
        String tenantId
) {
}
