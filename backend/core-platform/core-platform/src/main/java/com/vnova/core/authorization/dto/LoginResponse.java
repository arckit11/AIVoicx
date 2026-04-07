package com.vnova.core.authorization.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Login response payload containing the JWT token.
 *
 * @param accessToken the signed JWT token
 * @param tokenType   always "Bearer"
 * @param expiresIn   token lifetime in seconds
 */
public record LoginResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("expires_in") long expiresIn
) {
    public static LoginResponse bearer(String token, long expiresInSeconds) {
        return new LoginResponse(token, "Bearer", expiresInSeconds);
    }
}
