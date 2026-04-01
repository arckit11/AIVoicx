package com.vnova.core.commerce.controller;

import com.vnova.core.commerce.model.FakeOrderModel;
import com.vnova.core.commerce.service.FakeOrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for simulated commerce order tracking.
 */
@RestController
@RequestMapping("/v1/orders")
public class FakeOrderController {

    private final FakeOrderService fakeOrderService;

    public FakeOrderController(FakeOrderService fakeOrderService) {
        this.fakeOrderService = fakeOrderService;
    }

    /**
     * Retrieves the status of a given order IDs.
     * 
     * @param orderId Deterministic order ID, format: ORD-[numbers]
     * @return 200 OK with FakeOrderModel or 404/400 on error
     */
    @GetMapping("/{orderId}/status")
    public ResponseEntity<FakeOrderModel> getOrderStatus(@PathVariable String orderId) {
        FakeOrderModel model = fakeOrderService.getOrderStatus(orderId);
        return ResponseEntity.ok(model);
    }

    /**
     * Manually overrides an order to a specific status.
     * 
     * @param orderId Deterministic order ID
     * @param request Wrapper containing the new OrderStatus enum
     * @return 200 OK with confirmation details
     */
    @org.springframework.web.bind.annotation.PostMapping("/{orderId}/status/override")
    public ResponseEntity<com.vnova.core.commerce.model.OverrideResponseModel> overrideOrderStatus(
            @PathVariable String orderId,
            @org.springframework.web.bind.annotation.RequestBody com.vnova.core.commerce.model.OverrideRequestModel request) {
        
        if (request == null || request.getStatus() == null) {
            return ResponseEntity.badRequest().build();
        }

        fakeOrderService.setOverride(orderId, request.getStatus());
        
        return ResponseEntity.ok(new com.vnova.core.commerce.model.OverrideResponseModel(
                orderId,
                request.getStatus(),
                "Order status successfully overridden."
        ));
    }

    /**
     * Clears a manual override, restoring the order to its deterministic state.
     * 
     * @param orderId Deterministic order ID
     * @return 200 OK
     */
    @org.springframework.web.bind.annotation.DeleteMapping("/{orderId}/status/override")
    public ResponseEntity<java.util.Map<String, String>> clearOrderStatusOverride(@PathVariable String orderId) {
        fakeOrderService.clearOverride(orderId);
        return ResponseEntity.ok(java.util.Map.of(
            "order_id", orderId,
            "message", "Order override cleared. Restored to deterministic state."
        ));
    }
}
