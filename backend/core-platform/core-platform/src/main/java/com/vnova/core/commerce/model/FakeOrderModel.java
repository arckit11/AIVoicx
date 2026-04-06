package com.vnova.core.commerce.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

/**
 * Model representing a fake order status response.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FakeOrderModel {

    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("current_status")
    private OrderStatus status;

    @JsonProperty("estimated_delivery")
    private Instant estimatedDelivery;

    @JsonProperty("created_at")
    private Instant createdAt;

    @JsonProperty("last_updated")
    private Instant lastUpdated;

    @JsonProperty("timeline")
    private List<StatusEvent> timeline;

    public FakeOrderModel() {
    }

    public FakeOrderModel(String orderId, OrderStatus status, Instant estimatedDelivery, Instant createdAt, Instant lastUpdated, List<StatusEvent> timeline) {
        this.orderId = orderId;
        this.status = status;
        this.estimatedDelivery = estimatedDelivery;
        this.createdAt = createdAt;
        this.lastUpdated = lastUpdated;
        this.timeline = timeline;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public Instant getEstimatedDelivery() {
        return estimatedDelivery;
    }

    public void setEstimatedDelivery(Instant estimatedDelivery) {
        this.estimatedDelivery = estimatedDelivery;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(Instant lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public List<StatusEvent> getTimeline() {
        return timeline;
    }

    public void setTimeline(List<StatusEvent> timeline) {
        this.timeline = timeline;
    }

    public static class StatusEvent {
        @JsonProperty("status")
        private OrderStatus status;

        @JsonProperty("timestamp")
        private Instant timestamp;

        public StatusEvent() {
        }

        public StatusEvent(OrderStatus status, Instant timestamp) {
            this.status = status;
            this.timestamp = timestamp;
        }

        public OrderStatus getStatus() {
            return status;
        }

        public void setStatus(OrderStatus status) {
            this.status = status;
        }

        public Instant getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(Instant timestamp) {
            this.timestamp = timestamp;
        }
    }
}
