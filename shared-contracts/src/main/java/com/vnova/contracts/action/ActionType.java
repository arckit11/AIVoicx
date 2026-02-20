package com.vnova.contracts.action;

/**
 * Enumeration of all supported action types in the system.
 */
public enum ActionType {

    SEARCH_PRODUCT,
    ADD_TO_CART,
    REMOVE_FROM_CART,
    VIEW_CART,
    CHECKOUT,
    NAVIGATE,
    UNKNOWN;

    /**
     * Safely parse a string to an ActionType, defaulting to UNKNOWN.
     */
    public static ActionType fromString(String value) {
        if (value == null || value.isBlank()) {
            return UNKNOWN;
        }
        try {
            return valueOf(value.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            return UNKNOWN;
        }
    }
}
