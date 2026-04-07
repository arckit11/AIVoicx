package com.vnova.execution.commerce.handlers;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.core.plugin.PluginResponseBuilder;
import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Execution Layer handler for ORDER_CREATE.
 * 
 * Depends ONLY on OrderPlugin interface, not fake implementation.
 * Plugin routing is managed by OrderPluginManager based on configuration.
 */
@Component
public class OrderCreateHandler implements PluginActionHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderCreateHandler.class);

    private final OrderPluginManager orderPluginManager;
    private final PluginResponseBuilder responseBuilder;

    public OrderCreateHandler(OrderPluginManager orderPluginManager, PluginResponseBuilder responseBuilder) {
        this.orderPluginManager = orderPluginManager;
        this.responseBuilder = responseBuilder;
    }

    @Override
    public PluginAction supportedAction() {
        return PluginAction.ORDER_CREATE;
    }

    @Override
    public PluginResponse execute(PluginCommand command) {
        Map<String, Object> payload = command.payload();

        String checkoutSessionId = payload != null
                ? (String) payload.getOrDefault("checkout_session_id", "UNKNOWN")
                : "UNKNOWN";
        String paymentToken = payload != null
                ? (String) payload.getOrDefault("payment_token", "UNKNOWN")
                : "UNKNOWN";

        log.info("[correlationId={}] Creating order for checkout_session_id={}, payment_token={}",
                command.correlationId(), checkoutSessionId, maskToken(paymentToken));

        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        OrderCreateResponse createResponse = orderPlugin.createOrder(
            new OrderCreateRequest(checkoutSessionId, paymentToken));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order_id", createResponse.getOrderId());
        result.put("checkout_session_id", createResponse.getCheckoutSessionId());
        result.put("status", createResponse.getStatus());
        result.put("created_at", createResponse.getCreatedAt().toString());
        result.put("message", createResponse.getMessage());

        return responseBuilder.buildSuccess(command, result);
    }

    private String maskToken(String token) {
        if (token == null || token.length() <= 8) {
            return "****";
        }
        return token.substring(0, 4) + "****" + token.substring(token.length() - 4);
    }
}
