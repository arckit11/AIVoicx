package com.vnova.core.commerce.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request payload for manually overriding an order's status.
 */
public class OverrideRequestModel {

    @JsonProperty("status")
    private OrderStatus status;

    public OverrideRequestModel() {
    }

    public OverrideRequestModel(OrderStatus status) {
        this.status = status;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}
