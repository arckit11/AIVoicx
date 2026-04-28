package com.vnova.execution.commerce.fake;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.plugin.ProductExecutionGateway;
import com.vnova.execution.plugin.model.Product;

import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class FakeCartPluginTest {

    @Mock
    private ProductExecutionGateway productGateway;

    private FakeCartPlugin cartPlugin;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        cartPlugin = new FakeCartPlugin(productGateway);
        testProduct = new Product(
            "PROD001",
            "Test Product",
            "Electronics",
            new BigDecimal("1999.99"),
            "A test product",
            List.of("Electronics", "Gadgets"),
            10,
            "https://fakecdn.com/products/Test%20Product.jpg",
            "INR"
        );
    }

    @Test
    void addToCart_withValidProduct_successfullyAdds() {
        when(productGateway.getProductById("PROD001")).thenReturn(Mono.just(testProduct));

        CartResponse response = block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", 2)));

        assertNotNull(response);
        assertEquals("session1", response.getSessionId());
        assertEquals(1, response.getTotalItems());
        assertNotNull(response.getItems());
        assertEquals(1, response.getItems().size());

        Map<String, Object> item = response.getItems().get(0);
        assertEquals("PROD001", item.get("sku_id"));
        assertEquals("Test Product", item.get("name"));
        assertEquals(2, item.get("quantity"));
    }

    @Test
    void addToCart_withInvalidProduct_returnsError() {
        when(productGateway.getProductById("INVALID")).thenReturn(Mono.empty());

        CartResponse response = block(cartPlugin.addToCart(new CartRequest("session1", "INVALID", 1)));

        assertNotNull(response);
        assertEquals("session1", response.getSessionId());
        assertEquals(0, response.getTotalItems());
        assertTrue(response.getMessage().contains("not found"));
    }

    @Test
    void viewCart_withNoItems_returnsEmptyCart() {
        CartResponse response = block(cartPlugin.viewCart("session1"));

        assertNotNull(response);
        assertEquals("session1", response.getSessionId());
        assertEquals(0, response.getTotalItems());
        assertTrue(response.getMessage().contains("empty"));
    }

    @Test
    void addToCart_thenView_returnsAddedItems() {
        when(productGateway.getProductById("PROD001")).thenReturn(Mono.just(testProduct));

        block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", 1)));
        CartResponse viewResponse = block(cartPlugin.viewCart("session1"));

        assertEquals(1, viewResponse.getTotalItems());
        assertEquals(1, viewResponse.getItems().size());
        assertEquals("Test Product", viewResponse.getItems().get(0).get("name"));
    }

    @Test
    void removeFromCart_withExistingItem_removesSuccessfully() {
        when(productGateway.getProductById("PROD001")).thenReturn(Mono.just(testProduct));
        block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", 1)));

        CartResponse response = block(cartPlugin.removeFromCart(new CartRequest("session1", "PROD001", null)));

        assertEquals(0, response.getTotalItems());
        assertTrue(response.getMessage().contains("removed"));
    }

    @Test
    void removeFromCart_withNonExistentItem_returnsError() {
        CartResponse response = block(cartPlugin.removeFromCart(new CartRequest("session1", "INVALID", null)));

        assertNotNull(response);
        assertTrue(response.getMessage().contains("not found"));
    }

    @Test
    void sessionBased_differentSessionsHaveDifferentCarts() {
        Product product2 = new Product("PROD002", "Product 2", "Fashion", new BigDecimal("499.99"),
            "Another test product", List.of("Fashion", "Clothing"), 20,
            "https://fakecdn.com/products/Product%202.jpg", "INR");

        when(productGateway.getProductById("PROD001")).thenReturn(Mono.just(testProduct));
        when(productGateway.getProductById("PROD002")).thenReturn(Mono.just(product2));

        block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", 1)));
        block(cartPlugin.addToCart(new CartRequest("session2", "PROD002", 2)));

        CartResponse response1 = block(cartPlugin.viewCart("session1"));
        CartResponse response2 = block(cartPlugin.viewCart("session2"));

        assertEquals(1, response1.getTotalItems());
        assertEquals("Test Product", response1.getItems().get(0).get("name"));

        assertEquals(1, response2.getTotalItems());
        assertEquals("Product 2", response2.getItems().get(0).get("name"));
    }

    @Test
    void addToCart_multipleTimes_sameSKU_incrementsQuantity() {
        when(productGateway.getProductById("PROD001")).thenReturn(Mono.just(testProduct));

        block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", 2)));
        CartResponse response1 = block(cartPlugin.viewCart("session1"));

        block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", 3)));
        CartResponse response2 = block(cartPlugin.viewCart("session1"));

        assertEquals(1, response1.getTotalItems());
        assertEquals(2, (Integer) response1.getItems().get(0).get("quantity"));

        assertEquals(1, response2.getTotalItems());
        assertEquals(5, (Integer) response2.getItems().get(0).get("quantity"));
    }

    @Test
    void addToCart_nullSessionId_usesDefaultSession() {
        when(productGateway.getProductById("PROD001")).thenReturn(Mono.just(testProduct));

        CartResponse response = block(cartPlugin.addToCart(new CartRequest(null, "PROD001", 1)));

        assertEquals("default-session", response.getSessionId());
    }

    @Test
    void addToCart_negativeQuantity_throws() {
        assertThrows(IllegalArgumentException.class, () ->
            block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", -1))));
    }

    @Test
    void addToCart_nullRequest_throws() {
        assertThrows(IllegalArgumentException.class, () -> block(cartPlugin.addToCart(null)));
    }

    @Test
    void determinism_sameInputProducesConsistentCartItemIds() {
        when(productGateway.getProductById("PROD001")).thenReturn(Mono.just(testProduct));

        block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", 1)));
        CartResponse response1 = block(cartPlugin.viewCart("session1"));
        String cartItemId1 = (String) response1.getItems().get(0).get("cart_item_id");

        block(cartPlugin.addToCart(new CartRequest("session2", "PROD001", 1)));
        CartResponse response2 = block(cartPlugin.viewCart("session2"));
        String cartItemId2 = (String) response2.getItems().get(0).get("cart_item_id");

        assertNotEquals(cartItemId1, cartItemId2);

        CartResponse response3 = block(cartPlugin.viewCart("session1"));
        String cartItemId1Again = (String) response3.getItems().get(0).get("cart_item_id");
        assertEquals(cartItemId1, cartItemId1Again);
    }

    @Test
    void determinism_quantityCalculation_isDeterministic() {
        when(productGateway.getProductById("PROD001")).thenReturn(Mono.just(testProduct));

        block(cartPlugin.addToCart(new CartRequest("session1", "PROD001", 5)));
        CartResponse response = block(cartPlugin.viewCart("session1"));

        Map<String, Object> item = response.getItems().get(0);
        BigDecimal expectedLineTotal = new BigDecimal("1999.99").multiply(new BigDecimal("5"));

        assertEquals(expectedLineTotal, item.get("line_total"));
    }

    private static <T> T block(Mono<T> mono) {
        return mono.block();
    }
}
