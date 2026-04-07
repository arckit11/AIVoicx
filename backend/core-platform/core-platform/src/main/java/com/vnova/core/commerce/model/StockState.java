package com.vnova.core.commerce.model;

/**
 * Enumeration representing the stock state of a product.
 */
public enum StockState {
    /**
     * Product is in stock with normal quantity available.
     */
    IN_STOCK,

    /**
     * Product is in stock but with limited quantity (low stock condition).
     */
    LOW_STOCK,

    /**
     * Product is out of stock and unavailable for purchase.
     */
    OUT_OF_STOCK
}
