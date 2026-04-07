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

@Service
public class FakeOrderService {

    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("^ORD-\\d+$");
    private static final long SEED_EPOCH_SECONDS = 1704067200L;

    private final Map<String, OrderStatus> overrideMap = new ConcurrentHashMap<>();

    public FakeOrderModel getOrderStatus(String orderId) {
        validateOrderId(orderId);

        long hash = getDeterministicHash(orderId);
        OrderStatus currentStatus = deterministicStatus(hash);
        Instant createdAt = Instant.ofEpochSecond(SEED_EPOCH_SECONDS)
                .plus(Math.abs(hash) % (60 * 24 * 30), ChronoUnit.MINUTES);

        if (overrideMap.containsKey(orderId)) {
            currentStatus = overrideMap.get(orderId);
            List<FakeOrderModel.StatusEvent> timeline = buildTimeline(createdAt, currentStatus);
            Instant lastUpdated = Instant.now();
            Instant estimatedDelivery = estimatedDeliveryFor(createdAt, currentStatus);
            return new FakeOrderModel(orderId, currentStatus, estimatedDelivery, createdAt, lastUpdated, timeline);
        }

        List<FakeOrderModel.StatusEvent> timeline = buildTimeline(createdAt, currentStatus);
        Instant lastUpdated = timeline.isEmpty() ? createdAt : timeline.get(timeline.size() - 1).getTimestamp();
        Instant estimatedDelivery = estimatedDeliveryFor(createdAt, currentStatus);
        return new FakeOrderModel(orderId, currentStatus, estimatedDelivery, createdAt, lastUpdated, timeline);
    }

    public void setOverride(String orderId, OrderStatus status) {
        validateOrderId(orderId);
        if (status == null) {
            throw new IllegalArgumentException("Order status must not be null");
        }
        overrideMap.put(orderId, status);
    }

    public void clearOverride(String orderId) {
        validateOrderId(orderId);
        overrideMap.remove(orderId);
    }

    private void validateOrderId(String orderId) {
        if (orderId == null || !ORDER_ID_PATTERN.matcher(orderId).matches()) {
            throw new IllegalArgumentException("Invalid order format. Expected format: ORD-[numbers]");
        }
    }

    private OrderStatus deterministicStatus(long hash) {
        OrderStatus[] statuses = {
                OrderStatus.CREATED,
                OrderStatus.PAYMENT_PENDING,
                OrderStatus.PAYMENT_FAILED,
                OrderStatus.CONFIRMED,
                OrderStatus.SHIPPED,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED,
                OrderStatus.CANCELLED
        };
        return statuses[(int) (Math.abs(hash) % statuses.length)];
    }

    private long getDeterministicHash(String input) {
        long hash = 5381;
        for (int i = 0; i < input.length(); i++) {
            hash = ((hash << 5) + hash) + input.charAt(i);
        }
        return hash;
    }

    private Instant estimatedDeliveryFor(Instant createdAt, OrderStatus status) {
        if (status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED) {
            return null;
        }
        return createdAt.plus(3, ChronoUnit.DAYS);
    }

    private List<FakeOrderModel.StatusEvent> buildTimeline(Instant createdAt, OrderStatus currentStatus) {
        List<FakeOrderModel.StatusEvent> timeline = new ArrayList<>();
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

        Instant t = createdAt;
        OrderStatus[] progression = {
                OrderStatus.PAYMENT_PENDING,
                OrderStatus.CONFIRMED,
                OrderStatus.SHIPPED,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED
        };

        for (OrderStatus step : progression) {
            t = t.plus(10, ChronoUnit.HOURS);
            timeline.add(new FakeOrderModel.StatusEvent(step, t));
            if (step == currentStatus) {
                break;
            }
        }

        return timeline;
    }
}
