package com.vnova.execution.simulator;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.execution.cart.Cart;
import com.vnova.execution.cart.CartRepository;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RemoveFromCartHandler {

    private final CartRepository cartRepository;

    public RemoveFromCartHandler(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    public ExecutionResponse handle(ExecutionRequest request) {
        String sessionId = request.sessionId();
        String productId = (String) request.payload().getOrDefault("productId", "");

        Cart cart = cartRepository.getOrCreate(sessionId);
        boolean removed = cart.removeItem(productId);

        if (removed) {
            cartRepository.save(cart);
            return ExecutionResponse.success("Removed from cart", Map.of("cartSize", cart.getTotalItems()));
        }
        return ExecutionResponse.failure("Product not found in cart");
    }
}
