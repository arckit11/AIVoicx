package com.voixnova.core.actions;

/**
 * Defines all allowed platform actions.
 * This enum serves as the central registry of all valid actions that the AI
 * platform is allowed to request.
 */
public enum ActionType {
    CATALOG_SEARCH,
    CART_ADD,
    CART_VIEW,
    ORDER_STATUS,
    ADMIN_OVERRIDE_ORDER_STATUS,
    ADMIN_CLEAR_ORDER_OVERRIDE
}
