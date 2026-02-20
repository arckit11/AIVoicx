package com.vnova.execution.simulator;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.execution.cart.Cart;
import com.vnova.execution.cart.CartRepository;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ViewCartHandler {

    private final CartRepository cartRepository;

    public ViewCartHandler(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    public ExecutionResponse handle(ExecutionRequest request) {
        Cart cart = cartRepository.getOrCreate(request.sessionId());
        return ExecutionResponse.success(
                "Cart contents",
                Map.of("items", cart.getItems(), "totalItems", cart.getTotalItems())
        );
    }
}
