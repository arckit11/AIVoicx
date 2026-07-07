package com.vnova.execution.plugin.adapter;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import com.vnova.execution.plugin.adapter.dto.AddToCartRequest;
import com.vnova.execution.plugin.adapter.dto.CheckoutRequest;
import com.vnova.execution.plugin.adapter.dto.RemoveFromCartRequest;
import com.vnova.execution.plugin.adapter.dto.SearchProductsRequest;
import com.vnova.execution.plugin.formatter.ExecutionResponseFormatter;
import com.vnova.execution.plugin.model.ExecutionErrorCode;
import com.vnova.execution.plugin.model.ExecutionResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class FakeCommerceAdapterImpl implements FakeCommerceAdapter {

    
    private static final Logger log = LoggerFactory.getLogger(FakeCommerceAdapterImpl.class);
private final ExecutionResponseFormatter formatter;
private final CartPluginManager cartPluginManager;
private final OrderPluginManager orderPluginManager;

    public FakeCommerceAdapterImpl(
            ExecutionResponseFormatter formatter,
            CartPluginManager cartPluginManager,
            OrderPluginManager orderPluginManager) {
        this.formatter = formatter;
        this.cartPluginManager = cartPluginManager;
        this.orderPluginManager = orderPluginManager;
    }

    @Override
    public ExecutionResponse searchProducts(Map<String, Object> payload, String sessionId) {
        return executeSafely("SEARCH_PRODUCTS", sessionId, () -> {
            log.info("Transforming SEARCH_PRODUCTS payload for session {}", sessionId);
            SearchProductsRequest request = toSearchProductsRequest(payload, sessionId);

            log.info("Calling Fake Commerce SEARCH_PRODUCTS for session {}", sessionId);
            return Map.of(
                "status", "SUCCESS",
                "message", "Fake search products executed",
                "session_id", request.getSessionId()
            );
        });
    }

    @Override
    public ExecutionResponse addToCart(Map<String, Object> payload, String sessionId) {
        return executeSafely("ADD_TO_CART", sessionId, () -> {
            log.info("Transforming ADD_TO_CART payload for session {}", sessionId);
            AddToCartRequest request = toAddToCartRequest(payload, sessionId);

            log.info("Calling Fake Commerce ADD_TO_CART for session {}", sessionId);
            CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
            CartResponse cartResponse = cartPlugin.addToCart(
                    new CartRequest(request.getSessionId(), request.getProductId(), request.getQuantity()))
                    .block();

            if (cartResponse == null || cartResponse.getTotalItems() == null || cartResponse.getTotalItems() == 0) {
                throw new IllegalArgumentException("Product with ID " + request.getProductId() + " not found");
            }

            return Map.of(
                    "status", "SUCCESS",
                    "message", cartResponse.getMessage(),
                    "session_id", cartResponse.getSessionId(),
                    "cart", Map.of(
                            "total", cartResponse.getTotal(),
                            "total_items", cartResponse.getTotalItems(),
                            "items", cartResponse.getItems()));
        });
    }

    @Override
    public ExecutionResponse removeFromCart(Map<String, Object> payload, String sessionId) {
        return executeSafely("REMOVE_FROM_CART", sessionId, () -> {
            log.info("Transforming REMOVE_FROM_CART payload for session {}", sessionId);
            RemoveFromCartRequest request = toRemoveFromCartRequest(payload, sessionId);

            log.info("Calling Fake Commerce REMOVE_FROM_CART for session {}", sessionId);
            CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
            CartResponse cartResponse = cartPlugin.removeFromCart(
                    new CartRequest(request.getSessionId(), request.getProductId(), null))
                    .block();

            if (cartResponse == null) {
                throw new IllegalArgumentException("Unable to remove product from cart");
            }

            return Map.of(
                    "status", "SUCCESS",
                    "message", cartResponse.getMessage(),
                    "session_id", cartResponse.getSessionId(),
                    "cart", Map.of(
                            "total", cartResponse.getTotal(),
                            "total_items", cartResponse.getTotalItems(),
                            "items", cartResponse.getItems()));
        });
    }

    @Override
    public ExecutionResponse checkout(Map<String, Object> payload, String sessionId) {
        return executeSafely("CHECKOUT", sessionId, () -> {
            log.info("Transforming CHECKOUT payload for session {}", sessionId);
            CheckoutRequest request = toCheckoutRequest(payload, sessionId);

            if (request.getPaymentToken() == null || request.getPaymentToken().isBlank()) {
                throw new IllegalArgumentException("Field 'paymentToken' is required for CHECKOUT action");
            }

            log.info("Loading cart state for session {}", sessionId);
            CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
            CartResponse cartResponse = cartPlugin.viewCart(sessionId).block();

            if (cartResponse == null || cartResponse.getTotalItems() == null || cartResponse.getTotalItems() == 0
                    || cartResponse.getTotal() == null || cartResponse.getTotal().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Cannot checkout an empty cart");
            }

            log.info("Creating order for checkout session {}", sessionId);
            OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
            OrderCreateResponse orderResponse = orderPlugin.createOrder(
                    new OrderCreateRequest(request.getSessionId(), request.getPaymentToken()))
                    .block();

            Map<String, Object> checkoutData = new LinkedHashMap<>();
            checkoutData.put("status", "SUCCESS");
            checkoutData.put("message", "Checkout completed successfully");
            checkoutData.put("session_id", request.getSessionId());
            checkoutData.put("order", Map.of(
                    "order_id", orderResponse.getOrderId(),
                    "checkout_session_id", orderResponse.getCheckoutSessionId(),
                    "status", orderResponse.getStatus(),
                    "created_at", orderResponse.getCreatedAt(),
                    "message", orderResponse.getMessage()));
            checkoutData.put("cart", Map.of(
                    "total", cartResponse.getTotal(),
                    "total_items", cartResponse.getTotalItems(),
                    "items", cartResponse.getItems()));

            return checkoutData;
        });
    }

    private ExecutionResponse executeSafely(String operation, String sessionId, Supplier<Object> action) {
        try {
            Object data = action.get();
            return formatter.success(data, operation + " executed successfully", sessionId);
        } catch (IllegalArgumentException ex) {
            log.error("Error in {} for session {}: {}", operation, sessionId, ex.getMessage());
            return formatter.error(ExecutionErrorCode.INVALID_PAYLOAD, ex.getMessage(), sessionId);
        } catch (Exception ex) {
            log.error("Unexpected error in {} for session {}", operation, sessionId, ex);
            return formatter.error(ExecutionErrorCode.EXECUTION_FAILED, "Something went wrong during execution", sessionId);
        }
    }

    private AddToCartRequest toAddToCartRequest(Map<String, Object> payload, String sessionId) {
        requirePayload(payload);

        AddToCartRequest request = new AddToCartRequest();
        request.setProductId(requireString(payload, "productId"));
        request.setQuantity(requireInteger(payload, "quantity"));
        request.setSessionId(sessionId);
        return request;
    }

    private RemoveFromCartRequest toRemoveFromCartRequest(Map<String, Object> payload, String sessionId) {
        requirePayload(payload);

        RemoveFromCartRequest request = new RemoveFromCartRequest();
        request.setProductId(requireString(payload, "productId"));
        request.setSessionId(sessionId);
        return request;
    }

    private CheckoutRequest toCheckoutRequest(Map<String, Object> payload, String sessionId) {
        CheckoutRequest request = new CheckoutRequest();
        request.setSessionId(sessionId);
        request.setPaymentToken(getOptionalString(payload, "paymentToken"));

        if (request.getPaymentToken() == null) {
            request.setPaymentToken(getOptionalString(payload, "payment_token"));
        }

        return request;
    }

    private SearchProductsRequest toSearchProductsRequest(Map<String, Object> payload, String sessionId) {
        SearchProductsRequest request = new SearchProductsRequest();
        request.setQuery(getOptionalString(payload, "query"));
        request.setCategory(getOptionalString(payload, "category"));
        request.setMinPrice(getOptionalBigDecimal(payload, "minPrice"));
        request.setMaxPrice(getOptionalBigDecimal(payload, "maxPrice"));
        request.setLimit(getOptionalInteger(payload, "limit"));
        request.setSessionId(sessionId);
        return request;
    }

    private void requirePayload(Map<String, Object> payload) {
        if (payload == null) {
            throw new IllegalArgumentException("payload is required");
        }
    }

    private String requireString(Map<String, Object> payload, String fieldName) {
        Object value = payload.get(fieldName);
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        if (!(value instanceof String)) {
            throw new IllegalArgumentException(fieldName + " must be a string");
        }
        return (String) value;
    }

    private Integer requireInteger(Map<String, Object> payload, String fieldName) {
        Object value = payload.get(fieldName);
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return toInteger(value, fieldName);
    }

    private String getOptionalString(Map<String, Object> payload, String fieldName) {
        if (payload == null) {
            return null;
        }
        Object value = payload.get(fieldName);
        if (value == null) {
            return null;
        }
        if (!(value instanceof String)) {
            throw new IllegalArgumentException(fieldName + " must be a string");
        }
        return (String) value;
    }

    private Integer getOptionalInteger(Map<String, Object> payload, String fieldName) {
        if (payload == null) {
            return null;
        }
        Object value = payload.get(fieldName);
        if (value == null) {
            return null;
        }
        return toInteger(value, fieldName);
    }

    private BigDecimal getOptionalBigDecimal(Map<String, Object> payload, String fieldName) {
        if (payload == null) {
            return null;
        }
        Object value = payload.get(fieldName);
        if (value == null) {
            return null;
        }
        return toBigDecimal(value, fieldName);
    }

    private Integer toInteger(Object value, String fieldName) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.valueOf(text);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(fieldName + " must be a number", ex);
            }
        }
        throw new IllegalArgumentException(fieldName + " must be a number");
    }

    private BigDecimal toBigDecimal(Object value, String fieldName) {
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        if (value instanceof String text) {
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(fieldName + " must be a decimal number", ex);
            }
        }
        throw new IllegalArgumentException(fieldName + " must be a decimal number");
    }
}
