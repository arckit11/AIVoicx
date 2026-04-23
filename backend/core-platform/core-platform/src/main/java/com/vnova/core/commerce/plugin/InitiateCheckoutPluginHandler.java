package com.vnova.core.commerce.plugin;

import com.vnova.core.agent.AgentIdentifier;
import com.vnova.core.agent.AgentMetadata;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.execution.plugin.PluginResponseBuilder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Note: This handler remains in Core as it does not require business logic relocation.
 * It simply generates deterministic session IDs and URLs.
 * 
 * Handles {@link PluginAction#INITIATE_CHECKOUT}.
 *
 * <p>Generates a secure checkout session that the client application uses to
 * open a payment gateway UI (e.g., Stripe Checkout or Razorpay).
 * No sensitive payment data is ever requested or processed through the voice pipeline.</p>
 *
 * <p>This is a fake/simulated implementation suitable for development and testing.
 * In production, the checkout session would be created via the payment gateway's API.</p>
 */
@Component
@AgentIdentifier("commerce.initiate-checkout-plugin")
@AgentMetadata(
        name = "Checkout Initiation Plugin Agent",
        version = "1.0.0",
        description = "Creates a checkout session and returns the secure handoff details needed to complete payment.",
        goal = "Move an in-progress cart into a payable checkout flow."
)
public class InitiateCheckoutPluginHandler implements PluginActionHandler {

    private final PluginResponseBuilder responseBuilder;

    public InitiateCheckoutPluginHandler(PluginResponseBuilder responseBuilder) {
        this.responseBuilder = responseBuilder;
    }

    @Override
    public PluginAction supportedAction() {
        return PluginAction.INITIATE_CHECKOUT;
    }

    @Override
    public PluginResponse execute(PluginCommand command) {
        Map<String, Object> payload = command.payload();
        String sessionId = payload != null
                ? (String) payload.getOrDefault("session_id", command.sessionId())
                : command.sessionId();

        String checkoutSessionId = "cs_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        String checkoutUrl = "https://checkout.vnova.com/pay/" + checkoutSessionId;
        Instant expiresAt = Instant.now().plus(30, ChronoUnit.MINUTES);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("checkout_session_id", checkoutSessionId);
        result.put("checkout_url", checkoutUrl);
        result.put("expires_at", expiresAt.toString());
        result.put("message", "Your cart is ready. Please complete payment in the secure checkout screen.");

        return responseBuilder.buildSuccess(command, result);
    }
}
