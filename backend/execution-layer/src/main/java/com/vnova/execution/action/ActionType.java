package com.vnova.execution.action;

/**
 * Enumeration of supported actions in the Voice Commerce platform.
 * 
 * CONTRACT:
 * - Only these actions are allowed through /execute-action endpoint
 * - Invalid action strings automatically rejected during deserialization
 * - Ensures type-safe action handling
 * 
 * SUPPORTED ACTIONS:
 * - SEARCH_PRODUCTS: Search product catalog
 * - ADD_TO_CART: Add item to shopping cart
 * - REMOVE_FROM_CART: Remove item from shopping cart
 * - CHECKOUT: Begin/complete checkout process
 * 
 * ✓ TYPE-SAFE: Enum prevents invalid action values
 * ✓ FIXED SET: Only known actions allowed
 * ✓ EXTENSIBLE: Easy to add new actions
 */
public enum ActionType {

    /**
     * Search products in catalog by keyword or filters.
     * 
     * Required payload fields:
     * - (optional) query: Search keyword
     * - (optional) category: Filter by category
     * - (optional) limit: Result limit
     */
    SEARCH_PRODUCTS("search_products"),

    /**
     * Add item to shopping cart.
     * 
     * Required payload fields:
     * - productId: Product identifier (REQUIRED)
     * - quantity: Number of items (REQUIRED)
     * - sessionId: Cart session (optional, overridden by request sessionId)
     */
    ADD_TO_CART("add_to_cart"),

    /**
     * Remove item from shopping cart.
     * 
     * Required payload fields:
     * - productId: Product identifier (REQUIRED)
     * - sessionId: Cart session (optional, overridden by request sessionId)
     */
    REMOVE_FROM_CART("remove_from_cart"),

    /**
     * Check out - initiate or complete purchase.
     * 
     * Required payload fields:
     * - sessionId: Cart session (optional, overridden by request sessionId)
     * - (other checkout fields as needed)
     */
    CHECKOUT("checkout");

    private final String displayName;

    ActionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Parse action string to ActionType enum.
     * 
     * @param actionStr Action string (case-insensitive)
     * @return ActionType if valid, null if invalid
     */
    public static ActionType fromString(String actionStr) {
        if (actionStr == null) {
            return null;
        }
        try {
            return ActionType.valueOf(actionStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

}
