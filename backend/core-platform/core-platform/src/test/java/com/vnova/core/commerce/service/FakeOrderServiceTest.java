package com.vnova.core.commerce.service;

import com.vnova.core.commerce.model.FakeOrderModel;
import com.vnova.core.commerce.model.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FakeOrderServiceTest {

    private FakeOrderService service;

    @BeforeEach
    void setUp() {
        service = new FakeOrderService();
    }

    @Test
    void testGetOrderStatus_DeterministicValidId() {
        String orderId1 = "ORD-12345";
        
        FakeOrderModel model1 = service.getOrderStatus(orderId1);
        assertNotNull(model1);
        assertEquals(orderId1, model1.getOrderId());
        
        // Calling it again should yield exact same results (determinism)
        FakeOrderModel model2 = service.getOrderStatus(orderId1);
        assertEquals(model1.getStatus(), model2.getStatus());
        assertEquals(model1.getCreatedAt(), model2.getCreatedAt());
        assertEquals(model1.getLastUpdated(), model2.getLastUpdated());
        assertEquals(model1.getEstimatedDelivery(), model2.getEstimatedDelivery());
    }

    @Test
    void testGetOrderStatus_InvalidIdFormatThrowsException() {
        String invalidId = "INVALID-123";
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
           service.getOrderStatus(invalidId); 
        });
        assertTrue(exception.getMessage().contains("Invalid order format"));
    }

    @Test
    void testGetOrderStatus_DifferentIdsProduceDifferentResults() {
        // While theoretically possible to collide, usually these will have different status/dates
        FakeOrderModel model1 = service.getOrderStatus("ORD-1001");
        FakeOrderModel model2 = service.getOrderStatus("ORD-1002");
        
        // They should have different metadata
        assertNotEquals(model1.getCreatedAt(), model2.getCreatedAt());
    }
    
    @Test
    void testGetOrderStatus_TimelineIsPopulatedCorrectly() {
        FakeOrderModel model = service.getOrderStatus("ORD-1001");
        List<FakeOrderModel.StatusEvent> timeline = model.getTimeline();
        
        assertNotNull(timeline);
        assertFalse(timeline.isEmpty());
        // Always starts with CREATED
        assertEquals(OrderStatus.CREATED, timeline.get(0).getStatus());
        
        // The last timeline event timestamp should match lastUpdated
        assertEquals(timeline.get(timeline.size() - 1).getTimestamp(), model.getLastUpdated());
    }

    @Test
    void testGetOrderStatus_OverrideTakesPrecedence() {
        String orderId = "ORD-777";
        // Override the status
        service.setOverride(orderId, OrderStatus.DELIVERED);
        
        FakeOrderModel model = service.getOrderStatus(orderId);
        
        // Ensure overridden status is returned
        assertEquals(OrderStatus.DELIVERED, model.getStatus());
        // For overridden delivered, estimated delivery should be null
        assertNull(model.getEstimatedDelivery());
    }

    @Test
    void testGetOrderStatus_ClearOverrideRestoresDeterminism() {
        String orderId = "ORD-888";
        
        // Grab baseline deterministic status
        FakeOrderModel deterministicModel = service.getOrderStatus(orderId);
        OrderStatus baselineStatus = deterministicModel.getStatus();
        
        // Determine a different status to override with
        OrderStatus differentStatus = baselineStatus == OrderStatus.CREATED ? OrderStatus.SHIPPED : OrderStatus.CREATED;
        
        // Apply override
        service.setOverride(orderId, differentStatus);
        assertEquals(differentStatus, service.getOrderStatus(orderId).getStatus());
        
        // Clear override
        service.clearOverride(orderId);
        
        // Ensure baseline restored
        assertEquals(baselineStatus, service.getOrderStatus(orderId).getStatus());
    }
}
