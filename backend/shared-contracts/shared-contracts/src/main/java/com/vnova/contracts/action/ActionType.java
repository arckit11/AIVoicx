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
    SEARCH_PRODUCT,

    /** Add an item to the shopping cart. */
    ADD_TO_CART,

    /** Remove an item from the shopping cart. */
    REMOVE_FROM_CART,

    /** View the current shopping cart. */
    VIEW_CART,

    /** Initiate a secure checkout session — payment is handled client-side. */
    INITIATE_CHECKOUT,

    /** General conversational response — no side-effect action. */
    GENERAL
}
