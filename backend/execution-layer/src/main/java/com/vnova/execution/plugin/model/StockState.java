package com.vnova.execution.plugin.model;

/**
 * Enumeration of product stock states.
 * Used to indicate availability and urgency of restocking.
 */
public enum StockState {
    /**
     * Product is available in sufficient quantity (>= 5 units)
     */
    IN_STOCK,
    
    /**
     * Product is available but in limited quantity (1-4 units)
     */
    LOW_STOCK,
    
    /**
     * Product is out of stock (0 units)
     */
    OUT_OF_STOCK
}
