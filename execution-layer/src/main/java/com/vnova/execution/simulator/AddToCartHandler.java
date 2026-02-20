package com.vnova.execution.simulator;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.execution.cart.Cart;
import com.vnova.execution.cart.CartRepository;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class AddToCartHandler {

    private final CartRepository cartRepository;

    public AddToCartHandler(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    public ExecutionResponse handle(ExecutionRequest request) {
        String sessionId = request.sessionId();
        String productId = (String) request.payload().getOrDefault("productId", "");
        int quantity = (int) request.payload().getOrDefault("quantity", 1);

        Cart cart = cartRepository.getOrCreate(sessionId);
        cart.addItem(productId, quantity);
        cartRepository.save(cart);

        return ExecutionResponse.success(
                "Added to cart",
                Map.of("cartSize", cart.getTotalItems())
        );
    }
}
