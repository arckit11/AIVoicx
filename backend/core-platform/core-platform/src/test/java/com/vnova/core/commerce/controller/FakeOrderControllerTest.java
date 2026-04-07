package com.vnova.core.commerce.controller;

import com.vnova.core.commerce.service.FakeOrderService;
import com.vnova.core.commerce.model.FakeOrderModel;
import com.vnova.core.commerce.model.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class FakeOrderControllerTest {

    private FakeOrderService service;
    private FakeOrderController controller;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(FakeOrderService.class);
        controller = new FakeOrderController(service);
    }

    @Test
    void testGetOrderStatus_ReturnsOk() {
        FakeOrderModel mockModel = new FakeOrderModel("ORD-999", OrderStatus.SHIPPED, Instant.now(), Instant.now(), Instant.now(), List.of());
        when(service.getOrderStatus("ORD-999")).thenReturn(mockModel);
        
        ResponseEntity<FakeOrderModel> response = controller.getOrderStatus("ORD-999");
        
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(mockModel, response.getBody());
    }

    @Test
    void testOverrideOrderStatus_ReturnsOk() {
        com.vnova.core.commerce.model.OverrideRequestModel req = new com.vnova.core.commerce.model.OverrideRequestModel(OrderStatus.PAYMENT_FAILED);
        Mockito.doNothing().when(service).setOverride(anyString(), Mockito.any());
        
        ResponseEntity<com.vnova.core.commerce.model.OverrideResponseModel> response = controller.overrideOrderStatus("ORD-111", req);
        
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("ORD-111", response.getBody().getOrderId());
        assertEquals(OrderStatus.PAYMENT_FAILED, response.getBody().getStatus());
    }

    @Test
    void testOverrideOrderStatus_NullRequestReturnsBadRequest() {
        ResponseEntity<com.vnova.core.commerce.model.OverrideResponseModel> response = controller.overrideOrderStatus("ORD-111", null);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void testClearOrderStatusOverride_ReturnsOk() {
        Mockito.doNothing().when(service).clearOverride(anyString());
        
        ResponseEntity<java.util.Map<String, String>> response = controller.clearOrderStatusOverride("ORD-111");
        
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("ORD-111", response.getBody().get("order_id"));
    }
}
