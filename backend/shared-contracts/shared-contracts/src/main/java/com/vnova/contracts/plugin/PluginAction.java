package com.vnova.contracts.plugin;

/**
 * Defines all allowed plugin actions.
 *
 * <p>
 * Any command whose action is not in this enum must be rejected.
 * Pure Java — no Spring, no provider-specific annotations.
 * </p>
 */
public enum PluginAction {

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

    /** Initiate a secure checkout session — delegates payment to client-side gateway UI. */
    INITIATE_CHECKOUT,

    /** Create an order after receiving payment confirmation from the payment gateway. */
    ORDER_CREATE
}
