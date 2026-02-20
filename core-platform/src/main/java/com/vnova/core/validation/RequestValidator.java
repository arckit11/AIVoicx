package com.vnova.core.validation;

import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.core.exception.CoreException;
import com.vnova.core.exception.ErrorCodes;
import org.springframework.stereotype.Component;

/**
 * Validates incoming conversation requests.
 */
@Component
public class RequestValidator {

    public void validate(ConversationRequest request) {
        if (request == null) {
            throw new CoreException(ErrorCodes.INVALID_REQUEST, "Request must not be null");
        }
        if (request.userMessage() == null || request.userMessage().isBlank()) {
            throw new CoreException(ErrorCodes.INVALID_REQUEST, "User message must not be blank");
        }
    }
}
