package com.vnova.execution.commerce.handlers;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.core.plugin.PluginResponseBuilder;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Execution Layer handler for ORDER_STATUS.
 * 
 * Depends ONLY on OrderPlugin interface, not fake implementation.
 * Plugin routing is managed by OrderPluginManager based on configuration.
 */
@Component
public class OrderStatusHandler implements PluginActionHandler {

    private final OrderPluginManager orderPluginManager;
    private final PluginResponseBuilder responseBuilder;

    public OrderStatusHandler(OrderPluginManager orderPluginManager, PluginResponseBuilder responseBuilder) {
        this.orderPluginManager = orderPluginManager;
        this.responseBuilder = responseBuilder;
    }

    @Override
    public PluginAction supportedAction() {
        return PluginAction.ORDER_STATUS;
    }

    @Override
    public PluginResponse execute(PluginCommand command) {
        Map<String, Object> payload = command.payload();
        String orderId = payload != null ? (String) payload.getOrDefault("order_id", "") : "";

        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        OrderStatusResponse statusResponse = orderPlugin.getOrderStatus(new OrderStatusRequest(orderId));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order_id", statusResponse.getOrderId());
        result.put("current_status", statusResponse.getStatus());
        result.put("created_at", statusResponse.getCreatedAt() != null ? statusResponse.getCreatedAt().toString() : null);
        result.put("last_updated", statusResponse.getLastUpdated() != null ? statusResponse.getLastUpdated().toString() : null);

        if (statusResponse.getEstimatedDelivery() != null) {
            result.put("estimated_delivery", statusResponse.getEstimatedDelivery().toString());
        }

        if (statusResponse.getTimeline() != null) {
            List<Map<String, String>> timeline = statusResponse.getTimeline().stream()
                    .map(event -> {
                        Map<String, String> entry = new LinkedHashMap<>();
                        entry.put("status", event.getStatus());
                        entry.put("timestamp", event.getTimestamp().toString());
                        return entry;
                    })
                    .collect(Collectors.toList());
            result.put("timeline", timeline);
        }

        return responseBuilder.buildSuccess(command, result);
    }
}
