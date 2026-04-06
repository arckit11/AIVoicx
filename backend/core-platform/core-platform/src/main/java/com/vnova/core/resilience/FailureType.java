package com.vnova.core.resilience;

public enum FailureType {
    TRANSIENT,   // retry possible (network, timeout)
    PERMANENT    // invalid input, logic failure
, EMPTY_RESPONSE, TIMEOUT, NETWORK_ERROR, RATE_LIMIT, UNKNOWN
}