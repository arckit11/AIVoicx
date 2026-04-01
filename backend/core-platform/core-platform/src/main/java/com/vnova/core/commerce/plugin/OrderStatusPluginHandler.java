package com.vnova.core.commerce.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.commerce.model.FakeOrderModel;
import com.vnova.core.commerce.service.FakeOrderService;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.core.plugin.PluginResponseBuilder;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Fake Commerce handler for {@link PluginAction#ORDER_STATUS}.
 *
 * <p>Delegates to the existing {@link FakeOrderService} and converts
 * the result into a {@code PluginResponse}.</p>
 */
@Component
public class OrderStatusPluginHandler implements PluginActionHandler {

    private final FakeOrderService fakeOrderService;
    private final PluginResponseBuilder responseBuilder;

    public OrderStatusPluginHandler(FakeOrderService fakeOrderService, PluginResponseBuilder responseBuilder) {
        this.fakeOrderService = fakeOrderService;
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

        FakeOrderModel model = fakeOrderService.getOrderStatus(orderId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order_id", model.getOrderId());
        result.put("current_status", model.getStatus().name());
        result.put("created_at", model.getCreatedAt() != null ? model.getCreatedAt().toString() : null);
        result.put("last_updated", model.getLastUpdated() != null ? model.getLastUpdated().toString() : null);

        if (model.getEstimatedDelivery() != null) {
            result.put("estimated_delivery", model.getEstimatedDelivery().toString());
        }

        if (model.getTimeline() != null) {
            List<Map<String, String>> timeline = model.getTimeline().stream()
                    .map(event -> {
                        Map<String, String> entry = new LinkedHashMap<>();
                        entry.put("status", event.getStatus().name());
                        entry.put("timestamp", event.getTimestamp().toString());
                        return entry;
                    })
                    .collect(Collectors.toList());
            result.put("timeline", timeline);
        }

        return responseBuilder.buildSuccess(command, result);
    }
}
