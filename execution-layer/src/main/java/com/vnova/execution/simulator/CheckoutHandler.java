package com.vnova.execution.simulator;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.execution.cart.Cart;
import com.vnova.execution.cart.CartRepository;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class CheckoutHandler {

    private final CartRepository cartRepository;

    public CheckoutHandler(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    public ExecutionResponse handle(ExecutionRequest request) {
        Cart cart = cartRepository.getOrCreate(request.sessionId());

        if (cart.getItems().isEmpty()) {
            return ExecutionResponse.failure("Cart is empty — cannot checkout");
        }

        // Simulate checkout
        int totalItems = cart.getTotalItems();
        cart.clear();
        cartRepository.save(cart);

        return ExecutionResponse.success(
                "Checkout successful",
                Map.of("orderedItems", totalItems, "orderId", java.util.UUID.randomUUID().toString())
        );
    }
}
