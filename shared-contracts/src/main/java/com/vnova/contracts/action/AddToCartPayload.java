package com.vnova.contracts.action;

/**
 * Payload for the ADD_TO_CART action.
 */
public record AddToCartPayload(
        String productId,
        String productName,
        int quantity,
        String size,
        String color
) {
    public AddToCartPayload {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("productId must not be blank");
        }
        if (quantity <= 0) {
            quantity = 1;
        }
    }
}
