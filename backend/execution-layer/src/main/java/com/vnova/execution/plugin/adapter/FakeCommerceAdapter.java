package com.vnova.execution.plugin.adapter;

import java.util.Map;

import com.vnova.execution.plugin.model.ExecutionResponse;

public interface FakeCommerceAdapter {

    ExecutionResponse searchProducts(Map<String, Object> payload, String sessionId);

    ExecutionResponse addToCart(Map<String, Object> payload, String sessionId);

    ExecutionResponse removeFromCart(Map<String, Object> payload, String sessionId);

    ExecutionResponse checkout(Map<String, Object> payload, String sessionId);
}
