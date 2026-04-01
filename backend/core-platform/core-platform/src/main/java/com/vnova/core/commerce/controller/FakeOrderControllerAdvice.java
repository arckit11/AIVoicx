package com.vnova.core.commerce.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.Map;

/**
 * Handles exceptions natively thrown by the Fake Order modules, 
 * mapping them to HTTP standard responses to prevent 500s.
 */
@ControllerAdvice(assignableTypes = FakeOrderController.class)
public class FakeOrderControllerAdvice {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgumentException(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND) // As per requirement: invalid order -> 404
                .body(Map.of(
                        "error", "Order Not Found",
                        "message", ex.getMessage()
                ));
    }
}
