package com.voixnova.core.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.voixnova.core.actions.exception.InvalidActionException;
import com.voixnova.core.actions.exception.InvalidParameterTypeException;
import com.voixnova.core.actions.exception.MissingParameterException;
import com.voixnova.core.middleware.CorrelationIdHolder;

/**
 * Global exception handler that intercepts exceptions thrown by controllers
 * and returns a structured {@link ErrorResponse}.
 *
 * <p>The correlation ID is obtained from {@link CorrelationIdHolder},
 * which is populated by the {@code CorrelationIdFilter} earlier in the
 * request lifecycle.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidActionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidAction(InvalidActionException ex) {
        String correlationId = CorrelationIdHolder.get();
        logger.warn("InvalidActionException [{}]: {}", correlationId, ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                ErrorCode.INVALID_ACTION.name(),
                ex.getMessage(),
                correlationId,
                System.currentTimeMillis()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MissingParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingParameterException ex) {
        String correlationId = CorrelationIdHolder.get();
        logger.warn("MissingParameterException [{}]: {}", correlationId, ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                ErrorCode.MISSING_PARAMETER.name(),
                ex.getMessage(),
                correlationId,
                System.currentTimeMillis()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(InvalidParameterTypeException.class)
    public ResponseEntity<ErrorResponse> handleInvalidParameterType(InvalidParameterTypeException ex) {
        String correlationId = CorrelationIdHolder.get();
        logger.warn("InvalidParameterTypeException [{}]: {}", correlationId, ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                ErrorCode.INVALID_PARAMETER_TYPE.name(),
                ex.getMessage(),
                correlationId,
                System.currentTimeMillis()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        String correlationId = CorrelationIdHolder.get();
        logger.error("Unhandled exception [{}]: {}", correlationId, ex.getMessage(), ex);

        ErrorResponse response = new ErrorResponse(
                ErrorCode.INTERNAL_ERROR.name(),
                "An unexpected error occurred. Please contact support with correlationId: " + correlationId,
                correlationId,
                System.currentTimeMillis()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
