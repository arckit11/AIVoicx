package com.vnova.ai.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Global exception handler for LLM-related failures.
 *
 * <p>
 * Intercepts {@link LLMException} instances escaping through the controller
 * layer and converts them into structured {@link LLMErrorResponse} payloads
 * with the appropriate HTTP status code.
 * </p>
 *
 * <p>
 * This guarantees that raw provider errors <b>never</b> reach the client
 * as unstructured 500 responses.
 * </p>
 *
 * @since 1.0.0
 */
@RestControllerAdvice
public class LLMExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(LLMExceptionHandler.class);

    @ExceptionHandler(LLMException.class)
    public ResponseEntity<LLMErrorResponse> handleLLMException(LLMException ex) {
        log.error("LLM error [{}] provider='{}' model='{}' requestId='{}': {}",
                ex.errorType(), ex.provider(), ex.model(), ex.requestId(), ex.getMessage());

        LLMErrorResponse body = LLMErrorResponse.from(ex);
        HttpStatus status = HttpStatus.resolve(ex.httpStatus());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }

        return ResponseEntity.status(status).body(body);
    }
}
