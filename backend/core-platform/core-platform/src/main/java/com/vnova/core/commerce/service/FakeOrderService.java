package com.vnova.core.commerce.service;

import com.vnova.core.commerce.model.FakeOrderModel;
import com.vnova.core.commerce.model.OrderStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Deterministic service to simulate order status responses.
 * It uses the order ID to generate a predictable status and timeline.
 */
@Service
public class FakeOrderService {

    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("^ORD-\\d+$");
    // Seed epoch (for deterministic timestamps) e.g., 2024-01-01T00:00:00Z
    private static final long SEED_EPOCH_SECONDS = 1704067200L;
    
    private final Map<String, OrderStatus> overrideMap = new ConcurrentHashMap<>();

    /**
     * Sets a manual override for a specific order.
     */
    public void setOverride(String orderId, OrderStatus status) {
        if (!isValidOrderId(orderId)) {
            throw new IllegalArgumentException("Invalid order format. Expected format: ORD-[numbers]");
        }
        overrideMap.put(orderId, status);
    }

    /**
     * Clears a manual override for a specific order, returning it to deterministic logic.
     */
    public void clearOverride(String orderId) {
        if (!isValidOrderId(orderId)) {
            throw new IllegalArgumentException("Invalid order format. Expected format: ORD-[numbers]");
        }
        overrideMap.remove(orderId);
    }

    /**
     * Retrieves the fake order status deterministically based on the order ID, checking overrides first.
     * 
     * @param orderId The order ID to track
     * @return Model containing status details
     * @throws IllegalArgumentException if the order ID is malformed
     */
    public FakeOrderModel getOrderStatus(String orderId) {
        if (!isValidOrderId(orderId)) {
            throw new IllegalArgumentException("Invalid order format. Expected format: ORD-[numbers]");
        }

        // Generate deterministic values based on hash
        long hash = getDeterministicHash(orderId);
        
        // Use hash to pick a deterministic original status
        OrderStatus[] statuses = OrderStatus.values();
        int statusIndex = (int) (Math.abs(hash) % statuses.length);
        OrderStatus currentStatus = statuses[statusIndex];

        // Generate deterministic timestamps based on hash variation
        long timeOffsetMinutes = Math.abs(hash) % (60 * 24 * 30); // up to 30 days offset
        Instant createdAt = Instant.ofEpochSecond(SEED_EPOCH_SECONDS).plus(timeOffsetMinutes, ChronoUnit.MINUTES);
        
        // Check for manual override
        if (overrideMap.containsKey(orderId)) {
            currentStatus = overrideMap.get(orderId);
            
            // Rebuild the timeline up to the new status purely for display
            List<FakeOrderModel.StatusEvent> timeline = buildTimeline(createdAt, currentStatus);
            // Pin the last updated time to "now" to reflect manual intervention state change
            Instant lastUpdated = Instant.now();
            
            Instant estimatedDelivery = null;
            if (currentStatus != OrderStatus.DELIVERED && currentStatus != OrderStatus.CANCELLED) {
                estimatedDelivery = createdAt.plus(3, ChronoUnit.DAYS); 
            }
            
            return new FakeOrderModel(
                orderId,
                currentStatus,
                estimatedDelivery,
                createdAt,
                lastUpdated,
                timeline
            );
        }

        // Original logic without override
        List<FakeOrderModel.StatusEvent> timeline = buildTimeline(createdAt, currentStatus);
        Instant lastUpdated = timeline.isEmpty() ? createdAt : timeline.get(timeline.size() - 1).getTimestamp();
        
        Instant estimatedDelivery = null;
        if (currentStatus != OrderStatus.DELIVERED && currentStatus != OrderStatus.CANCELLED) {
            estimatedDelivery = createdAt.plus(3, ChronoUnit.DAYS); 
        }

        return new FakeOrderModel(
                orderId,
                currentStatus,
                estimatedDelivery,
                createdAt,
                lastUpdated,
                timeline
        );
    }

    private boolean isValidOrderId(String orderId) {
        return orderId != null && ORDER_ID_PATTERN.matcher(orderId).matches();
    }

    /**
     * Creates a simple custom deterministic hash for the string
     */
    private long getDeterministicHash(String input) {
        long hash = 5381;
        for (int i = 0; i < input.length(); i++) {
            hash = ((hash << 5) + hash) + input.charAt(i);
        }
        return hash;
    }

    private List<FakeOrderModel.StatusEvent> buildTimeline(Instant createdAt, OrderStatus currentStatus) {
        List<FakeOrderModel.StatusEvent> timeline = new ArrayList<>();
        
        // Always starts as CREATED
        timeline.add(new FakeOrderModel.StatusEvent(OrderStatus.CREATED, createdAt));

        if (currentStatus == OrderStatus.CREATED) {
            return timeline;
        }

        if (currentStatus == OrderStatus.CANCELLED) {
            timeline.add(new FakeOrderModel.StatusEvent(OrderStatus.CANCELLED, createdAt.plus(1, ChronoUnit.HOURS)));
            return timeline;
        }

        if (currentStatus == OrderStatus.PAYMENT_FAILED) {
            timeline.add(new FakeOrderModel.StatusEvent(OrderStatus.PAYMENT_FAILED, createdAt.plus(5, ChronoUnit.MINUTES)));
            return timeline;
        }

        // For other progressive states, build a timeline
        Instant t = createdAt;
        List<OrderStatus> standardProgression = List.of(
            OrderStatus.PAYMENT_PENDING,
            OrderStatus.CONFIRMED,
            OrderStatus.SHIPPED,
            OrderStatus.OUT_FOR_DELIVERY,
            OrderStatus.DELIVERED
        );

        for (OrderStatus step : standardProgression) {
            t = t.plus(10, ChronoUnit.HOURS);
            timeline.add(new FakeOrderModel.StatusEvent(step, t));
            if (step == currentStatus) {
                break;
            }
        }
        
        return timeline;
    }
}
