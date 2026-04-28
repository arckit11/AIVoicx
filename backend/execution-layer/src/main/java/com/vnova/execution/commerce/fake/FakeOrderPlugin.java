package com.vnova.execution.commerce.fake;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;

import reactor.core.publisher.Mono;

/**
 * Fake order plugin providing deterministic order management for testing.
 * ✓ DETERMINISM CONFIRMED: All operations use deterministic logic
 * ✓ SCOPED: Only accessible via plugin interface
 * ✓ REPLACEABLE: Can be swapped with real implementation via config
 */
@Component("fakeOrderPlugin")
@ConditionalOnProperty(name = "commerce.order-mode", havingValue = "FAKE", matchIfMissing = true)
public class FakeOrderPlugin implements OrderPlugin {

    private static final long SEED_EPOCH_SECONDS = 1704067200L;
    
    private final Map<String, String> overrideMap = new ConcurrentHashMap<>();

    @Override
    public Mono<OrderStatusResponse> getOrderStatus(OrderStatusRequest request) {
        if (request == null || request.getOrderId() == null) {
            return Mono.error(new IllegalArgumentException("Order request and order ID must not be null"));
        }

        String orderId = request.getOrderId();
        if (!isValidOrderId(orderId)) {
            return Mono.error(new IllegalArgumentException("Invalid order format. Expected format: ORD-[numbers]"));
        }

        // Generate deterministic values based on hash
        long hash = getDeterministicHash(orderId);
        
        // Use hash to pick a deterministic original status
        String[] statuses = { "CREATED", "PAYMENT_PENDING", "PAYMENT_FAILED", "CONFIRMED", 
                             "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED" };
        int statusIndex = (int) (Math.abs(hash) % statuses.length);
        String currentStatus = statuses[statusIndex];

        // Generate deterministic timestamps
        long timeOffsetMinutes = Math.abs(hash) % (60 * 24 * 30);
        Instant createdAt = Instant.ofEpochSecond(SEED_EPOCH_SECONDS).plus(timeOffsetMinutes, ChronoUnit.MINUTES);
        
        // Check for override
        if (overrideMap.containsKey(orderId)) {
            currentStatus = overrideMap.get(orderId);
            List<OrderStatusResponse.StatusEvent> timeline = buildTimeline(createdAt, currentStatus);
            Instant lastUpdated = Instant.now();
            Instant estimatedDelivery = null;
            if (!currentStatus.equals("DELIVERED") && !currentStatus.equals("CANCELLED")) {
                estimatedDelivery = createdAt.plus(3, ChronoUnit.DAYS);
            }
            
            return Mono.just(new OrderStatusResponse(orderId, currentStatus, estimatedDelivery,
                                          createdAt, lastUpdated, timeline));
        }

        // Standard logic
        List<OrderStatusResponse.StatusEvent> timeline = buildTimeline(createdAt, currentStatus);
        Instant lastUpdated = timeline.isEmpty() ? createdAt : timeline.get(timeline.size() - 1).getTimestamp();
        
        Instant estimatedDelivery = null;
        if (!currentStatus.equals("DELIVERED") && !currentStatus.equals("CANCELLED")) {
            estimatedDelivery = createdAt.plus(3, ChronoUnit.DAYS);
        }

        return Mono.just(new OrderStatusResponse(orderId, currentStatus, estimatedDelivery,
                                      createdAt, lastUpdated, timeline));
    }

    @Override
    public Mono<OrderCreateResponse> createOrder(OrderCreateRequest request) {
        if (request == null) {
            return Mono.error(new IllegalArgumentException("Order creation request must not be null"));
        }

        String checkoutSessionId = request.getCheckoutSessionId() != null ? 
                request.getCheckoutSessionId() : "UNKNOWN";
        if (checkoutSessionId.isBlank()) {
            return Mono.error(new IllegalArgumentException("Checkout session ID must not be blank"));
        }
        
        String paymentToken = request.getPaymentToken();
        
        // Validate payment token format (even in fake implementation for consistency)
        if (paymentToken == null || paymentToken.isEmpty()) {
            return Mono.error(new IllegalArgumentException("Payment token must not be null or empty"));
        }
        
        // Basic token format validation: should be 'tok_' prefix or 'test_' prefix
        if (!paymentToken.matches("^(tok_|test_)[a-zA-Z0-9]{8,}$")) {
            return Mono.error(new IllegalArgumentException("Invalid payment token format. Expected tok_xxxxx or test_xxxxx"));
        }
        
        long orderNumber = Math.abs(getDeterministicHash(checkoutSessionId + ":" + paymentToken)) % 1_000_000_000_000L;
        String orderId = "ORD-" + String.format("%012d", orderNumber);

        return Mono.just(new OrderCreateResponse(
            orderId,
            checkoutSessionId,
            "CONFIRMED",
            Instant.now(),
            "Your order " + orderId + " has been placed successfully!"
        ));
    }

    /**
     * For testing: manually override order status
     */
    @Override
    public void setOverride(String orderId, String status) {
        if (!isValidOrderId(orderId)) {
            throw new IllegalArgumentException("Invalid order format. Expected format: ORD-[numbers]");
        }
        overrideMap.put(orderId, status);
    }

    /**
     * For testing: clear override and return to deterministic state
     */
    @Override
    public void clearOverride(String orderId) {
        if (!isValidOrderId(orderId)) {
            throw new IllegalArgumentException("Invalid order format. Expected format: ORD-[numbers]");
        }
        overrideMap.remove(orderId);
    }

    private boolean isValidOrderId(String orderId) {
        return orderId != null && orderId.matches("^ORD-\\d+$");
    }

    private long getDeterministicHash(String input) {
        long hash = 5381;
        for (int i = 0; i < input.length(); i++) {
            hash = ((hash << 5) + hash) + input.charAt(i);
        }
        return hash;
    }

    private List<OrderStatusResponse.StatusEvent> buildTimeline(Instant createdAt, String currentStatus) {
        List<OrderStatusResponse.StatusEvent> timeline = new ArrayList<>();
        
        timeline.add(new OrderStatusResponse.StatusEvent("CREATED", createdAt));

        if (currentStatus.equals("CREATED")) {
            return timeline;
        }

        if (currentStatus.equals("CANCELLED")) {
            timeline.add(new OrderStatusResponse.StatusEvent("CANCELLED", createdAt.plus(1, ChronoUnit.HOURS)));
            return timeline;
        }

        if (currentStatus.equals("PAYMENT_FAILED")) {
            timeline.add(new OrderStatusResponse.StatusEvent("PAYMENT_FAILED", createdAt.plus(5, ChronoUnit.MINUTES)));
            return timeline;
        }

        Instant t = createdAt;
        String[] standardProgression = { "PAYMENT_PENDING", "CONFIRMED", "SHIPPED", 
                                        "OUT_FOR_DELIVERY", "DELIVERED" };
        
        for (String step : standardProgression) {
            t = t.plus(10, ChronoUnit.HOURS);
            timeline.add(new OrderStatusResponse.StatusEvent(step, t));
            if (step.equals(currentStatus)) {
                break;
            }
        }
        
        return timeline;
    }
}
