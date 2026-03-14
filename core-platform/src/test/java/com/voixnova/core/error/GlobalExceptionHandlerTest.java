package com.voixnova.core.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.voixnova.core.actions.exception.InvalidActionException;
import com.voixnova.core.actions.exception.MissingParameterException;
import com.voixnova.core.middleware.CorrelationIdHolder;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        CorrelationIdHolder.set("test-correlation-id");
    }

    @Test
    void handleInvalidAction_ReturnsHttp400WithErrorCode() {
        // Arrange
        InvalidActionException exception = new InvalidActionException("Action 'unknown' is invalid");

        // Act
        ResponseEntity<ErrorResponse> responseEntity = exceptionHandler.handleInvalidAction(exception);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        ErrorResponse response = responseEntity.getBody();
        assertNotNull(response);
        assertEquals(ErrorCode.INVALID_ACTION.name(), response.getErrorCode());
        assertEquals("Action 'unknown' is invalid", response.getMessage());
        assertEquals("test-correlation-id", response.getCorrelationId());
        assertTrue(response.getTimestamp() > 0);
    }

    @Test
    void handleMissingParameter_ReturnsHttp400WithErrorCode() {
        // Arrange
        MissingParameterException exception = new MissingParameterException(List.of("userId", "query"));

        // Act
        ResponseEntity<ErrorResponse> responseEntity = exceptionHandler.handleMissingParameter(exception);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        ErrorResponse response = responseEntity.getBody();
        assertNotNull(response);
        assertEquals(ErrorCode.MISSING_PARAMETER.name(), response.getErrorCode());
        assertEquals("Missing required fields: [userId, query]", response.getMessage());
        assertEquals("test-correlation-id", response.getCorrelationId());
        assertTrue(response.getTimestamp() > 0);
    }

    @Test
    void handleGenericException_ReturnsHttp500WithErrorCode() {
        // Arrange
        Exception exception = new RuntimeException("Database connection failed");

        // Act
        ResponseEntity<ErrorResponse> responseEntity = exceptionHandler.handleGenericException(exception);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        ErrorResponse response = responseEntity.getBody();
        assertNotNull(response);
        assertEquals(ErrorCode.INTERNAL_ERROR.name(), response.getErrorCode());
        assertTrue(response.getMessage().contains("test-correlation-id"));
        assertEquals("test-correlation-id", response.getCorrelationId());
        assertTrue(response.getTimestamp() > 0);
    }
}
