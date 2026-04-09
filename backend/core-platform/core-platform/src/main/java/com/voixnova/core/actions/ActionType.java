package com.voixnova.core.actions;

/**
 * Supported action types handled by the action execution pipeline.
 */
public enum ActionType {
    CATALOG_SEARCH,
    CART_ADD,
    CART_VIEW,
    ORDER_STATUS,
    ADMIN_OVERRIDE_ORDER_STATUS,
    ADMIN_CLEAR_ORDER_OVERRIDE,
    INITIATE_CHECKOUT,
    ORDER_CREATE
}
