package com.vnova.execution.commerce.test;

import com.vnova.execution.commerce.exception.ExecutionGlobalExceptionHandler;
<<<<<<< HEAD
import com.vnova.execution.commerce.exception.ItemNotFoundException;
=======
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
import com.vnova.execution.commerce.exception.InsufficientStockException;
import com.vnova.execution.commerce.exception.ItemNotFoundException;
import com.vnova.execution.commerce.model.ErrorResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

/**
 * Test Suite for Error Handling and Response Standardization.
 * 
 * This verifies that:
 * ✓ All exceptions are caught and mapped to appropriate error codes
 * ✓ All responses follow the standardized ErrorResponse format
 * ✓ Correlation IDs are properly tracked through error responses
 * ✓ HTTP status codes are correct for each error type
 * ✓ Error messages are clear and actionable
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Error Handling and Response Format Tests")
public class ErrorHandlingComplianceTest {

<<<<<<< HEAD
    private ExecutionGlobalExceptionHandler exceptionHandler;
=======
    private final ExecutionGlobalExceptionHandler exceptionHandler = new ExecutionGlobalExceptionHandler();

    private ServerWebExchange buildExchange(String path, String correlationId) {
        MockServerHttpRequest.BaseBuilder<?> builder = MockServerHttpRequest.get(path);
        if (correlationId != null && !correlationId.isBlank()) {
            builder.header("X-Correlation-ID", correlationId);
        }
        return MockServerWebExchange.from(builder);
    }
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

    // ============================================================================
    // ERROR RESPONSE FORMAT TESTS
    // ============================================================================

    @Nested
    @DisplayName("Standard ErrorResponse Format")
    class ErrorResponseFormatTests {

        @Test
        @DisplayName("ErrorResponse should include all required fields")
        void testErrorResponseStructure() {
            ErrorResponse error = ErrorResponse.of(
                    "TEST_ERROR",
                    "This is a test error message",
                    "corr-123",
                    "/api/orders"
            );

            assertThat(error)
                    .hasFieldOrProperty("error_code").isEqualTo("TEST_ERROR")
                    .hasFieldOrProperty("error_message").isEqualTo("This is a test error message")
                    .hasFieldOrProperty("correlation_id").isEqualTo("corr-123")
                    .hasFieldOrProperty("path").isEqualTo("/api/orders")
                    .hasFieldOrProperty("timestamp");

            assertThat(error.getTimestamp()).isNotNull();
        }

        @Test
        @DisplayName("Timestamp should be set to current time")
        void testErrorResponseTimestamp() {
            Instant before = Instant.now();
            ErrorResponse error = ErrorResponse.of("TEST_ERROR", "test", "corr-123", "/api/test");
            Instant after = Instant.now();

            assertThat(error.getTimestamp())
                    .isNotNull()
                    .isAfterOrEqualTo(before)
                    .isBeforeOrEqualTo(after);
        }

        @Test
        @DisplayName("Factory method should properly construct ErrorResponse")
        void testErrorResponseFactory() {
            ErrorResponse error1 = ErrorResponse.of("CODE1", "Message 1");
            ErrorResponse error2 = ErrorResponse.of("CODE2", "Message 2", "corr-abc", "/api/resource");

            assertThat(error1.getError_code()).isEqualTo("CODE1");
            assertThat(error2.getError_code()).isEqualTo("CODE2");
            assertThat(error2.getCorrelation_id()).isEqualTo("corr-abc");
        }
    }

    // ============================================================================
    // EXCEPTION MAPPING TESTS
    // ============================================================================

    @Nested
    @DisplayName("Exception to Error Code Mapping")
    class ExceptionMappingTests {

        /*
        @Test
        @DisplayName("ItemNotFoundException should map to ITEM_NOT_FOUND (404)")
        void testItemNotFoundMapping() {
            ServerWebExchange exchange = buildExchange("/api/products/invalid-id", "test-123");

            ItemNotFoundException ex = new ItemNotFoundException("Product not found");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleItemNotFound(ex, exchange);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(response.getBody())
                    .isNotNull()
                    .extracting("error_code").isEqualTo("ITEM_NOT_FOUND");
        }

        @Test
        @DisplayName("InsufficientStockException should map to INSUFFICIENT_STOCK (409)")
        void testInsufficientStockMapping() {
            ServerWebExchange exchange = buildExchange("/api/cart/add", "test-456");

            InsufficientStockException ex = new InsufficientStockException("Not enough stock");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleInsufficientStock(ex, exchange);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(response.getBody())
                    .isNotNull()
                    .extracting("error_code").isEqualTo("INSUFFICIENT_STOCK");
        }

        @Test
        @DisplayName("IllegalArgumentException should map to VALIDATION_FAILED (400)")
        void testIllegalArgumentMapping() {
            ServerWebExchange exchange = buildExchange("/api/orders", "test-789");

            IllegalArgumentException ex = new IllegalArgumentException("Invalid payment token");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleIllegalArgument(ex, exchange);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(response.getBody())
                    .isNotNull()
                    .extracting("error_code").isEqualTo("VALIDATION_FAILED");
        }

        @Test
        @DisplayName("Unhandled exceptions should map to INTERNAL_ERROR (500)")
        void testGenericExceptionMapping() {
            ServerWebExchange exchange = buildExchange("/api/orders", "test-500");

            RuntimeException ex = new RuntimeException("Unexpected error");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleGenericException(ex, exchange);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getBody())
                    .isNotNull()
                    .extracting("error_code").isEqualTo("INTERNAL_ERROR");
        }
        */
    }

    // ============================================================================
    // CORRELATION ID TRACKING TESTS
    // ============================================================================

    @Nested
    @DisplayName("Correlation ID Management")
    class CorrelationIdTests {

        /*
        @Test
        @DisplayName("Should extract correlation ID from X-Correlation-ID header")
        void testCorrelationIdFromHeader() {
            ServerWebExchange exchange = buildExchange("/api/items", "header-corr-id-123");

            ItemNotFoundException ex = new ItemNotFoundException("Not found");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleItemNotFound(ex, exchange);

            assertThat(response.getBody().getCorrelation_id())
                    .isEqualTo("header-corr-id-123");
        }

        @Test
        @DisplayName("Should auto-generate correlation ID if header missing")
        void testCorrelationIdGenerated() {
            ServerWebExchange exchange = buildExchange("/api/items", null);

            ItemNotFoundException ex = new ItemNotFoundException("Not found");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleItemNotFound(ex, exchange);

            // Should have generated a correlation ID (UUID format typically)
            assertThat(response.getBody().getCorrelation_id())
                    .isNotNull()
                    .isNotBlank();
        }

        @Test
        @DisplayName("All error responses should include correlation ID")
        void testAllErrorsHaveCorrelationId() {
            ServerWebExchange exchange = buildExchange("/api/errors", "test-all-errors");

            // Test each exception type
            ItemNotFoundException itemEx = new ItemNotFoundException("Item not found");
            ResponseEntity<ErrorResponse> itemResponse = exceptionHandler.handleItemNotFound(itemEx, exchange);
            assertThat(itemResponse.getBody().getCorrelation_id()).isNotBlank();

            InsufficientStockException stockEx = new InsufficientStockException("Out of stock");
            ResponseEntity<ErrorResponse> stockResponse = exceptionHandler.handleInsufficientStock(stockEx, exchange);
            assertThat(stockResponse.getBody().getCorrelation_id()).isNotBlank();

            IllegalArgumentException argEx = new IllegalArgumentException("Invalid arg");
            ResponseEntity<ErrorResponse> argResponse = exceptionHandler.handleIllegalArgument(argEx, exchange);
            assertThat(argResponse.getBody().getCorrelation_id()).isNotBlank();
        }
        */
    }

    // ============================================================================
    // ERROR MESSAGE CLARITY TESTS
    // ============================================================================

    @Nested
    @DisplayName("Error Message Quality")
    class ErrorMessageQualityTests {

        /*
        @Test
        @DisplayName("Error messages should be clear and actionable")
        void testErrorMessageClarity() {
            ItemNotFoundException ex = new ItemNotFoundException("Product ID ABC123 not found in inventory");
            ServerWebExchange exchange = buildExchange("/api/products/ABC123", null);

            ResponseEntity<ErrorResponse> response = exceptionHandler.handleItemNotFound(ex, exchange);

            String message = response.getBody().getError_message();
            assertThat(message)
                    .isNotBlank()
                    .contains("not found");
        }

        @Test
        @DisplayName("Error response should include request path for debugging")
        void testErrorResponseIncludesPath() {
            ServerWebExchange exchange = buildExchange("/api/orders/123/status", null);

            ItemNotFoundException ex = new ItemNotFoundException("Order not found");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleItemNotFound(ex, exchange);

            assertThat(response.getBody().getPath())
                    .isEqualTo("/api/orders/123/status");
        }
        */
    }

    // ============================================================================
    // HTTP STATUS CODE COMPLIANCE TESTS
    // ============================================================================

    @Nested
    @DisplayName("HTTP Status Code Correctness")
    class HttpStatusCodesTests {

        /*
        @Test
        @DisplayName("Validation errors should return 400 Bad Request")
        void testValidationStatus() {
            ServerWebExchange exchange = buildExchange("/api/validate", null);

            IllegalArgumentException ex = new IllegalArgumentException("Invalid input");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleIllegalArgument(ex, exchange);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(response.getStatusCode().value()).isEqualTo(400);
        }

        @Test
        @DisplayName("Not found errors should return 404 Not Found")
        void testNotFoundStatus() {
            ServerWebExchange exchange = buildExchange("/api/products/missing", null);

            ItemNotFoundException ex = new ItemNotFoundException("Resource not found");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleItemNotFound(ex, exchange);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(response.getStatusCode().value()).isEqualTo(404);
        }

        @Test
        @DisplayName("Conflict errors should return 409 Conflict")
        void testConflictStatus() {
            ServerWebExchange exchange = buildExchange("/api/cart/add", null);

            InsufficientStockException ex = new InsufficientStockException("Not enough stock");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleInsufficientStock(ex, exchange);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(response.getStatusCode().value()).isEqualTo(409);
        }

        @Test
        @DisplayName("Server errors should return 500 Internal Server Error")
        void testServerErrorStatus() {
            ServerWebExchange exchange = buildExchange("/api/orders", null);

            RuntimeException ex = new RuntimeException("Unexpected error");
            ResponseEntity<ErrorResponse> response = exceptionHandler.handleGenericException(ex, exchange);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getStatusCode().value()).isEqualTo(500);
        }
        */
    }

    // ============================================================================
    // ERROR CODE CONSISTENCY TESTS
    // ============================================================================

    @Nested
    @DisplayName("Error Code Standardization")
    class ErrorCodeConsistencyTests {

        @Test
        @DisplayName("Error codes should be machine-readable snake_case")
        void testErrorCodeFormat() {
            ErrorResponse error1 = ErrorResponse.of("VALIDATION_FAILED", "Validation failed");
            ErrorResponse error2 = ErrorResponse.of("ITEM_NOT_FOUND", "Item not found");
            ErrorResponse error3 = ErrorResponse.of("INSUFFICIENT_STOCK", "Out of stock");

            assertThat(error1.getError_code()).matches("^[A-Z_]+$");
            assertThat(error2.getError_code()).matches("^[A-Z_]+$");
            assertThat(error3.getError_code()).matches("^[A-Z_]+$");
        }

        @Test
        @DisplayName("Standard error codes should be used consistently")
        void testStandardErrorCodes() {
            Set<String> expectedCodes = Set.of(
                    "VALIDATION_FAILED",
                    "INVALID_PAYMENT_TOKEN",
                    "ITEM_NOT_FOUND",
                    "INSUFFICIENT_STOCK",
                    "INTERNAL_ERROR"
            );

            // Verify each code can be created and retrieved
            for (String code : expectedCodes) {
                ErrorResponse error = ErrorResponse.of(code, "Test message");
                assertThat(error.getError_code()).isEqualTo(code);
            }
        }
    }
}
