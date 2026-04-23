package com.vnova.execution.plugin.handler;

import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.adapter.FakeCommerceAdapter;
import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ActionType;
import com.vnova.execution.plugin.model.ExecutionResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for SEARCH_PRODUCTS action.
 *
 * Responsible for processing search requests:
 * - Accepts query, category, and limit parameters
 * - Searches product catalog
 * - Returns matching products
 *
 * ISOLATION CHECKLIST:
 * ✅ Single Responsibility: Handles ONLY SEARCH_PRODUCTS action
 * ✅ No Cross-Handler Calls: Does NOT call AddToCartHandler, CheckoutHandler, etc.
 * ✅ No Shared State: Does NOT use static/global variables
 * ✅ Constructor Injection: All dependencies via constructor only
 * ✅ Stateless Instance: No request-specific data in fields
 * ✅ Independent: Can be unit tested without Spring context
 * ✅ Isolated Logging: Logs its own execution with handler name
 *
 * KEY ISOLATION POINT:
 * - This handler searches products but does NOT add them to cart
 * - Adding to cart is AddToCartHandler's responsibility
 * - No cross-calling: SearchProductsHandler does NOT call AddToCartHandler
 * - Completely independent flow
 *
 * DEPENDENCIES:
 * - FakeCommerceAdapter (adapter layer for commerce operations)
 *
 * DESIGN:
 * - @Service: Spring component for dependency injection
 * - @Slf4j: Lombok logging (one logger per handler)
 * - implements ActionHandler: Part of plugin architecture
 *
 * FUTURE INTEGRATION:
 * - Adapter can be swapped to call real commerce APIs
 * - Handler remains unchanged and delegates to adapter
 *
 * @see ActionHandler Handler contract and isolation requirements
 * @see com.vnova.execution.plugin.model.ActionType SEARCH_PRODUCTS action type
 */
@Service
public class SearchProductsHandler implements ActionHandler {

    
    private static final Logger log = LoggerFactory.getLogger(SearchProductsHandler.class);
private final FakeCommerceAdapter adapter;

    public SearchProductsHandler(FakeCommerceAdapter adapter) {
        this.adapter = adapter;
    }

    @Override
    public ActionType getSupportedAction() {
        return ActionType.SEARCH_PRODUCTS;
    }

    @Override
    public ExecutionResponse handle(ActionExecutionRequest request) {
        log.info("SearchProductsHandler: Processing SEARCH_PRODUCTS action for session: {}", request.getSessionId());

        return adapter.searchProducts(request.getPayload(), request.getSessionId());
    }

}
