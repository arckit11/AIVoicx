package com.vnova.contracts.action;

/**
 * Supported action types that an AI response can trigger.
 *
 * <p>
 * Pure Java — no Spring, no provider-specific annotations.
 * </p>
 */
public enum ActionType {

    /** Search for products in the catalog. */
    CATALOG_SEARCH,

    /** Add an item to the shopping cart. */
    CART_ADD,

    /** Remove an item from the shopping cart. */
    CART_REMOVE,

    /** View the current shopping cart. */
    CART_VIEW,

    /** Retrieve the status of an existing order. */
    ORDER_STATUS,

    /** Admin: Force override an order status. */
    ADMIN_OVERRIDE_ORDER_STATUS,

    /** Admin: Clear an order override. */
    ADMIN_CLEAR_ORDER_OVERRIDE,

    /** Initiate a secure checkout session. */
    INITIATE_CHECKOUT,

    /** Create an order after payment. */
    ORDER_CREATE,

    /** General conversational response. */
    GENERAL
}
