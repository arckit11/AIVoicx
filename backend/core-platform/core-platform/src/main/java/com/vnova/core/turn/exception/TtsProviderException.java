package com.vnova.core.turn.exception;

/**
 * Exception representing a failure from a third-party Text-to-Speech provider.
 * Captures provider identity and HTTP status for structured error reporting.
 */
public class TtsProviderException extends RuntimeException {

    private final String providerName;
    private final int httpStatus;

    public TtsProviderException(String providerName, int httpStatus, String message) {
        super(message);
        this.providerName = providerName;
        this.httpStatus = httpStatus;
    }

    public TtsProviderException(String providerName, int httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.providerName = providerName;
        this.httpStatus = httpStatus;
    }

    public String getProviderName() {
        return providerName;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
