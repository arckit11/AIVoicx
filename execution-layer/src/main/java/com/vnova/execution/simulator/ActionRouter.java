package com.vnova.execution.simulator;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import org.springframework.stereotype.Component;

/**
 * Routes execution requests to the appropriate handler based on action type.
 */
@Component
public class ActionRouter {

    private final SearchProductHandler searchProductHandler;
    private final AddToCartHandler addToCartHandler;
    private final RemoveFromCartHandler removeFromCartHandler;
    private final ViewCartHandler viewCartHandler;
    private final CheckoutHandler checkoutHandler;

    public ActionRouter(SearchProductHandler searchProductHandler,
                         AddToCartHandler addToCartHandler,
                         RemoveFromCartHandler removeFromCartHandler,
                         ViewCartHandler viewCartHandler,
                         CheckoutHandler checkoutHandler) {
        this.searchProductHandler = searchProductHandler;
        this.addToCartHandler = addToCartHandler;
        this.removeFromCartHandler = removeFromCartHandler;
        this.viewCartHandler = viewCartHandler;
        this.checkoutHandler = checkoutHandler;
    }

    public ExecutionResponse route(ExecutionRequest request) {
        return switch (request.actionType()) {
            case SEARCH_PRODUCT  -> searchProductHandler.handle(request);
            case ADD_TO_CART     -> addToCartHandler.handle(request);
            case REMOVE_FROM_CART -> removeFromCartHandler.handle(request);
            case VIEW_CART       -> viewCartHandler.handle(request);
            case CHECKOUT        -> checkoutHandler.handle(request);
            default              -> ExecutionResponse.failure("Unsupported action: " + request.actionType());
        };
    }
}
