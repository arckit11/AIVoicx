package com.vnova.core.commerce.plugin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.agent.AgentIdentifier;
import com.vnova.core.agent.AgentMetadata;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import com.vnova.execution.plugin.PluginResponseBuilder;

import reactor.core.publisher.Mono;

@Component
@AgentIdentifier("commerce.order-status-plugin")
@AgentMetadata(
        name = "Order Status Plugin Agent",
        version = "1.0.0",
        description = "Processes order status plugin commands and maps order plugin data into a structured response.",
        goal = "Return a shopper-friendly order status timeline and delivery view."
)
public class OrderStatusPluginHandler implements PluginActionHandler {

    private final OrderPluginManager orderPluginManager;
    private final PluginResponseBuilder responseBuilder;

    public OrderStatusPluginHandler(OrderPluginManager orderPluginManager, PluginResponseBuilder responseBuilder) {
        this.orderPluginManager = orderPluginManager;
        this.responseBuilder = responseBuilder;
    }

    @Override
    public PluginAction supportedAction() {
        return PluginAction.ORDER_STATUS;
    }

    @Override
    public PluginResponse execute(PluginCommand command) {
        return executeReactive(command).toFuture().join();
    }

    @Override
    public Mono<PluginResponse> executeReactive(PluginCommand command) {
        Map<String, Object> payload = command.payload();
        String orderId = payload != null ? (String) payload.getOrDefault("order_id", "") : "";

        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        return orderPlugin.getOrderStatus(new OrderStatusRequest(orderId))
                .map(statusResponse -> responseBuilder.buildSuccess(command, toResult(statusResponse)));
    }

    private Map<String, Object> toResult(OrderStatusResponse statusResponse) {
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

        return result;
    }
}
