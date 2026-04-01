package com.vnova.contracts.llm;

/**
 * Standardized exception model for the LLM abstraction layer.
 *
 * <p>
 * Thrown by {@link LLMAdapter} implementations when interacting with
 * the underlying LLM provider fails. Encapsulates a standard set of
 * error codes so the core platform can handle timeouts, rate limits,
 * and provider errors consistently, regardless of the vendor.
 * </p>
 */
public class LLMException extends RuntimeException {

    /**
     * Standardized error codes for LLM operations.
     */
    public enum ErrorCode {
        /** The provider took too long to respond. */
        LLM_TIMEOUT,

        /**
         * The provider returned an error (e.g., 500 Internal Server Error, invalid
         * prompt).
         */
        LLM_PROVIDER_ERROR,

        /** The platform or provider hit a rate limit (e.g., 429 Too Many Requests). */
        LLM_RATE_LIMIT,

        /** Authentication or authorization failed with the provider. */
        LLM_AUTH_ERROR,

        /** The provider's response could not be parsed or mapped. */
        LLM_MAPPING_ERROR,

        /** An unexpected error occurred. */
        LLM_UNKNOWN_ERROR
    }

    private final ErrorCode errorCode;

    /**
     * Constructs a new LLM exception with the specified error code and message.
     *
     * @param errorCode the standardized error code
     * @param message   the detail message
     */
    public LLMException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * Constructs a new LLM exception with the specified error code, message, and
     * cause.
     *
     * @param errorCode the standardized error code
     * @param message   the detail message
     * @param cause     the underlying cause
     */
    public LLMException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    /**
     * Returns the standardized error code for this exception.
     *
     * @return the error code
     */
    public ErrorCode getErrorCode() {
        return errorCode;
    }

    @Override
    public String toString() {
        return "LLMException{" +
                "errorCode=" + errorCode +
                ", message='" + getMessage() + '\'' +
                '}';
    }
}
