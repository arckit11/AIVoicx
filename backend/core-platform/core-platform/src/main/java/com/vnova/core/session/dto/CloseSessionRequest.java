package com.vnova.core.session.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Request body for closing a session.
 * 
 * @param reason an optional reason for closing the session (e.g. USER_ENDED, TIMEOUT, SYSTEM_TERMINATED)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CloseSessionRequest(
        String reason
) {
}
