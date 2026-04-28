package com.vnova.execution.plugin.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vnova.execution.plugin.data.InMemoryProductRepository;
import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

class FakeProductCatalogPluginTest {

    private FakeProductCatalogPlugin catalogPlugin;

    @BeforeEach
    void setUp() {
        catalogPlugin = new FakeProductCatalogPlugin(new InMemoryProductRepository());
    }

    @Test
    void getAllProducts_returns42Products() {
        List<Product> all = collect(catalogPlugin.getAllProducts());
        assertEquals(42, all.size());
    }

    @Test
    void getProductById_withValidId_returnsProduct() {
        Product product = block(catalogPlugin.getProductById("PROD001"));

        assertNotNull(product);
        assertEquals("PROD001", product.getId());
        assertEquals("Apple iPhone 14 Pro", product.getName());
    }

    @Test
    void getProductById_withInvalidId_returnsEmpty() {
        assertNull(block(catalogPlugin.getProductById("INVALID_ID")));
    }

    @Test
    void getProductsByCategory_withElectronics_returns11Products() {
        List<Product> electronics = collect(catalogPlugin.getProductsByCategory("Electronics"));

        assertEquals(11, electronics.size());
        assertTrue(electronics.stream().allMatch(p -> p.getCategory().equalsIgnoreCase("Electronics")));
    }

    @Test
    void getProductsByCategory_caseInsensitive_returns11Products() {
        List<Product> electronics1 = collect(catalogPlugin.getProductsByCategory("electronics"));
        List<Product> electronics2 = collect(catalogPlugin.getProductsByCategory("ELECTRONICS"));
        List<Product> electronics3 = collect(catalogPlugin.getProductsByCategory("Electronics"));

        assertEquals(11, electronics1.size());
        assertEquals(11, electronics2.size());
        assertEquals(11, electronics3.size());
        assertEquals(electronics1.size(), electronics2.size());
    }

    @Test
    void getProductsByCategory_nonExistent_returnsEmpty() {
        assertTrue(collect(catalogPlugin.getProductsByCategory("NonExistentCategory")).isEmpty());
    }

    @Test
    void getProductsByCategoryMulti_withElectronics_returns11Products() {
        List<Product> electronics = collect(catalogPlugin.getProductsByCategoryMulti("electronics"));

        assertEquals(11, electronics.size());
        assertTrue(electronics.stream().allMatch(p ->
                p.getCategories() != null
                        && p.getCategories().stream().anyMatch(c -> c.equalsIgnoreCase("electronics"))));
    }

    @Test
    void getProductsByCategoryMulti_withSmartphones_returns2Products() {
        assertEquals(2, collect(catalogPlugin.getProductsByCategoryMulti("smartphones")).size());
    }

    @Test
    void getProductsByCategoryMulti_caseInsensitive() {
        List<Product> lower = collect(catalogPlugin.getProductsByCategoryMulti("electronics"));
        List<Product> upper = collect(catalogPlugin.getProductsByCategoryMulti("ELECTRONICS"));

        assertEquals(lower.size(), upper.size());
    }

    @Test
    void getProductsByStockState_inStock_returns24Products() {
        List<Product> inStock = collect(catalogPlugin.getProductsByStockState(StockState.IN_STOCK));

        assertEquals(24, inStock.size());
        assertTrue(inStock.stream().allMatch(p -> p.getStockState() == StockState.IN_STOCK));
    }

    @Test
    void getProductsByStockState_lowStock_returns10Products() {
        List<Product> lowStock = collect(catalogPlugin.getProductsByStockState(StockState.LOW_STOCK));

        assertEquals(10, lowStock.size());
        assertTrue(lowStock.stream().allMatch(p -> p.getStockState() == StockState.LOW_STOCK));
    }

    @Test
    void getProductsByStockState_outOfStock_returns8Products() {
        List<Product> outOfStock = collect(catalogPlugin.getProductsByStockState(StockState.OUT_OF_STOCK));

        assertEquals(8, outOfStock.size());
        assertTrue(outOfStock.stream().allMatch(p -> p.getStockState() == StockState.OUT_OF_STOCK));
    }

    @Test
    void getProductsByStockState_allStatesTotal42() {
        int total = collect(catalogPlugin.getProductsByStockState(StockState.IN_STOCK)).size()
                + collect(catalogPlugin.getProductsByStockState(StockState.LOW_STOCK)).size()
                + collect(catalogPlugin.getProductsByStockState(StockState.OUT_OF_STOCK)).size();
        assertEquals(42, total);
    }

    @Test
    void searchProducts_withIphone_returns1Product() {
        List<Product> results = collect(catalogPlugin.searchProducts("iphone"));

        assertEquals(1, results.size());
        assertEquals("PROD001", results.get(0).getId());
    }

    @Test
    void searchProducts_caseInsensitive() {
        List<Product> lower = collect(catalogPlugin.searchProducts("iphone"));
        List<Product> upper = collect(catalogPlugin.searchProducts("IPHONE"));
        List<Product> mixed = collect(catalogPlugin.searchProducts("iPhone"));

        assertEquals(lower.size(), upper.size());
        assertEquals(lower.size(), mixed.size());
    }

    @Test
    void searchProducts_byDescription_findsCameras() {
        List<Product> cameras = collect(catalogPlugin.searchProducts("camera"));

        assertTrue(cameras.size() >= 2);
        assertTrue(cameras.stream().anyMatch(p -> p.getId().equals("PROD005")));
        assertTrue(cameras.stream().anyMatch(p -> p.getId().equals("PROD010")));
    }

    @Test
    void searchProducts_isDeterministic() {
        List<Product> call1 = collect(catalogPlugin.searchProducts("smartphone"));
        List<Product> call2 = collect(catalogPlugin.searchProducts("smartphone"));
        List<Product> call3 = collect(catalogPlugin.searchProducts("smartphone"));

        assertEquals(call1.size(), call2.size());
        assertEquals(call2.size(), call3.size());

        for (int i = 0; i < call1.size(); i++) {
            assertEquals(call1.get(i).getId(), call2.get(i).getId());
            assertEquals(call2.get(i).getId(), call3.get(i).getId());
        }
    }

    @Test
    void getProductsByCategory_isDeterministic() {
        List<Product> call1 = collect(catalogPlugin.getProductsByCategory("Fashion"));
        List<Product> call2 = collect(catalogPlugin.getProductsByCategory("Fashion"));

        assertEquals(call1.size(), call2.size());
        for (int i = 0; i < call1.size(); i++) {
            assertEquals(call1.get(i).getId(), call2.get(i).getId());
        }
    }

    @Test
    void stockState_quantity0_isOutOfStock() {
        Product product = block(catalogPlugin.getProductById("PROD002"));

        assertNotNull(product);
        assertEquals(0, product.getStockQuantity());
        assertEquals(StockState.OUT_OF_STOCK, product.getStockState());
    }

    @Test
    void stockState_quantity1to4_isLowStock() {
        Product product = block(catalogPlugin.getProductById("PROD004"));

        assertNotNull(product);
        assertEquals(2, product.getStockQuantity());
        assertEquals(StockState.LOW_STOCK, product.getStockState());
    }

    @Test
    void stockState_quantity5plus_isInStock() {
        Product product = block(catalogPlugin.getProductById("PROD001"));

        assertNotNull(product);
        assertEquals(5, product.getStockQuantity());
        assertEquals(StockState.IN_STOCK, product.getStockState());
    }

    @Test
    void products_haveValidCategories() {
        for (Product p : collect(catalogPlugin.getAllProducts())) {
            assertNotNull(p.getCategory(), "Product " + p.getId() + " should have a category");
            assertNotNull(p.getCategories(), "Product " + p.getId() + " categories list should not be null");
            assertFalse(p.getCategories().isEmpty(), "Product " + p.getId() + " should have at least one category");
        }
    }

    @Test
    void products_haveValidPrices() {
        for (Product p : collect(catalogPlugin.getAllProducts())) {
            assertNotNull(p.getPrice(), "Product " + p.getId() + " should have a price");
            assertTrue(p.getPrice().compareTo(BigDecimal.ZERO) > 0,
                    "Product " + p.getId() + " price should be positive");
        }
    }

    @Test
    void products_haveStockState() {
        for (Product p : collect(catalogPlugin.getAllProducts())) {
            assertNotNull(p.getStockState(), "Product " + p.getId() + " should have stock state");
        }
    }

    private static List<Product> collect(Flux<Product> products) {
        return products.collectList().block();
    }

    private static Product block(Mono<Product> product) {
        return product.block();
    }
}
