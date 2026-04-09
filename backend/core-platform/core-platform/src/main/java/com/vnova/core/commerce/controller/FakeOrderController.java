package com.vnova.core.commerce.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.commerce.model.FakeOrderModel;
import com.vnova.core.commerce.model.OverrideRequestModel;
import com.vnova.core.commerce.model.OverrideResponseModel;
import com.vnova.core.commerce.service.FakeOrderService;

@RestController
@RequestMapping("/api/fake-orders")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174", "http://localhost:5175", "http://localhost:5176", "http://localhost:3000"})
public class FakeOrderController {

    private final FakeOrderService service;

    public FakeOrderController(FakeOrderService service) {
        this.service = service;
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<FakeOrderModel> getOrderStatus(@PathVariable String orderId) {
        return ResponseEntity.ok(service.getOrderStatus(orderId));
    }

    @PostMapping("/{orderId}/override")
    public ResponseEntity<OverrideResponseModel> overrideOrderStatus(@PathVariable String orderId,
                                                                     @RequestBody(required = false) OverrideRequestModel request) {
        if (request == null || request.getStatus() == null) {
            return ResponseEntity.badRequest().build();
        }

        service.setOverride(orderId, request.getStatus());
        OverrideResponseModel response = new OverrideResponseModel(
                orderId,
                request.getStatus(),
                "Order status successfully overridden.");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{orderId}/override")
    public ResponseEntity<Map<String, String>> clearOrderStatusOverride(@PathVariable String orderId) {
        service.clearOverride(orderId);
        return new ResponseEntity<>(
                Map.of(
                        "order_id", orderId,
                        "message", "Order override cleared. Restored to deterministic state."),
                HttpStatus.OK);
    }
}
