package com.vnova.core.commerce.plugin;

import com.vnova.core.agent.AgentIdentifier;
import com.vnova.core.agent.AgentMetadata;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.execution.plugin.PluginResponseBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * ⚠️ DEPRECATED: This handler is deprecated and should not be used.
 * 
 * Use: com.vnova.execution.commerce.handlers.OrderCreateHandler (in Execution Layer)
 * 
 * This remains only for backward compatibility during migration.
 * It is NOT registered as a @Component and will not be discovered by Spring.
 * 
 * Handles {@link PluginAction#ORDER_CREATE}.
 *
 * <p>Creates an order after the payment gateway confirms successful payment.
 * This handler is invoked by the Core platform backend (triggered by a payment
 * gateway callback/webhook), <strong>never</strong> directly from the voice pipeline.</p>
 *
 * <p>This is a fake/simulated implementation suitable for development and testing.
 * In production, this would persist the order and integrate with fulfilment systems.</p>
 */
@Component
@AgentIdentifier("commerce.order-create-plugin")
@AgentMetadata(
        name = "Order Create Plugin Agent",
        version = "1.0.0",
        description = "Creates an order after checkout confirmation and returns the resulting order record details.",
        goal = "Convert a successful checkout into a confirmed order."
)
public class OrderCreatePluginHandler implements PluginActionHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatePluginHandler.class);

    private final PluginResponseBuilder responseBuilder;

    public OrderCreatePluginHandler(PluginResponseBuilder responseBuilder) {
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

        String orderId = "ORD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order_id", orderId);
        result.put("checkout_session_id", checkoutSessionId);
        result.put("status", "CONFIRMED");
        result.put("created_at", Instant.now().toString());
        result.put("message", "Your order " + orderId + " has been placed successfully!");

        return responseBuilder.buildSuccess(command, result);
    }

    /**
     * Masks a payment token for safe logging — shows only the first 4 and last 4 characters.
     */
    private String maskToken(String token) {
        if (token == null || token.length() <= 8) {
            return "****";
        }
        return token.substring(0, 4) + "****" + token.substring(token.length() - 4);
    }
}
