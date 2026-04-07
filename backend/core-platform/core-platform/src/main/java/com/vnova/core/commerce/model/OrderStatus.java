package com.vnova.core.commerce.model;

/**
 * Enum defining deterministic order statuses for tracking simulation.
 */
public enum OrderStatus {
    CREATED,
    PAYMENT_PENDING,
    PAYMENT_FAILED,
    CONFIRMED,
    SHIPPED,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED
}
