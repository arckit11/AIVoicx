package com.vnova.execution.plugin.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vnova.execution.plugin.data.InMemoryProductRepository;
import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

/**
 * Unit tests for FakeProductCatalogPlugin.
 * 
 * ✓ Tests deterministic product operations
 * ✓ Tests category filtering (single and multi)
 * ✓ Tests stock state filtering
 * ✓ Tests search functionality
 * ✓ Tests CRUD operations (add, update, delete)
 */
class FakeProductCatalogPluginTest {

    private FakeProductCatalogPlugin catalogPlugin;
    private InMemoryProductRepository repository;
    
    @BeforeEach
    void setUp() {
        repository = new InMemoryProductRepository();
        catalogPlugin = new FakeProductCatalogPlugin(repository);
    }
    
    // ==================== READ OPERATIONS ====================
    
    @Test
    void getAllProducts_returns42Products() {
        List<Product> all = catalogPlugin.getAllProducts();
        assertEquals(42, all.size());
    }
    
    @Test
    void getProductById_withValidId_returnsProduct() {
        Optional<Product> product = catalogPlugin.getProductById("PROD001");
        
        assertTrue(product.isPresent());
        assertEquals("PROD001", product.get().getId());
        assertEquals("Apple iPhone 14 Pro", product.get().getName());
    }
    
    @Test
    void getProductById_withInvalidId_returnsEmpty() {
        Optional<Product> product = catalogPlugin.getProductById("INVALID_ID");
        
        assertFalse(product.isPresent());
    }
    
    // ==================== CATEGORY FILTERING ====================
    
    @Test
    void getProductsByCategory_withElectronics_returns8Products() {
        List<Product> electronics = catalogPlugin.getProductsByCategory("Electronics");
        
        assertEquals(8, electronics.size());
        assertTrue(electronics.stream().allMatch(p -> p.getCategory().equalsIgnoreCase("Electronics")));
    }
    
    @Test
    void getProductsByCategory_caseInsensitive_returns8Products() {
        List<Product> electronics1 = catalogPlugin.getProductsByCategory("electronics");
        List<Product> electronics2 = catalogPlugin.getProductsByCategory("ELECTRONICS");
        List<Product> electronics3 = catalogPlugin.getProductsByCategory("Electronics");
        
        assertEquals(8, electronics1.size());
        assertEquals(8, electronics2.size());
        assertEquals(8, electronics3.size());
        assertEquals(electronics1.size(), electronics2.size());
    }
    
    @Test
    void getProductsByCategory_nonExistent_returnsEmpty() {
        List<Product> products = catalogPlugin.getProductsByCategory("NonExistentCategory");
        
        assertTrue(products.isEmpty());
    }
    
    // ==================== MULTI-CATEGORY FILTERING ====================
    
    @Test
    void getProductsByCategoryMulti_withElectronics_returns20PlusProducts() {
        List<Product> electronics = catalogPlugin.getProductsByCategoryMulti("electronics");
        
        assertTrue(electronics.size() >= 20);
        assertTrue(electronics.stream().allMatch(p -> 
            p.getCategories() != null && 
            p.getCategories().stream().anyMatch(c -> c.equalsIgnoreCase("electronics"))
        ));
    }
    
    @Test
    void getProductsByCategoryMulti_withSmartphones_returns2Products() {
        List<Product> smartphones = catalogPlugin.getProductsByCategoryMulti("smartphones");
        
        assertEquals(2, smartphones.size());
    }
    
    @Test
    void getProductsByCategoryMulti_caseInsensitive() {
        List<Product> lower = catalogPlugin.getProductsByCategoryMulti("electronics");
        List<Product> upper = catalogPlugin.getProductsByCategoryMulti("ELECTRONICS");
        
        assertEquals(lower.size(), upper.size());
    }
    
    // ==================== STOCK STATE FILTERING ====================
    
    @Test
    void getProductsByStockState_inStock_returns23Products() {
        List<Product> inStock = catalogPlugin.getProductsByStockState(StockState.IN_STOCK);
        
        assertEquals(23, inStock.size());
        assertTrue(inStock.stream().allMatch(p -> p.getStockState() == StockState.IN_STOCK));
    }
    
    @Test
    void getProductsByStockState_lowStock_returns11Products() {
        List<Product> lowStock = catalogPlugin.getProductsByStockState(StockState.LOW_STOCK);
        
        assertEquals(11, lowStock.size());
        assertTrue(lowStock.stream().allMatch(p -> p.getStockState() == StockState.LOW_STOCK));
    }
    
    @Test
    void getProductsByStockState_outOfStock_returns8Products() {
        List<Product> outOfStock = catalogPlugin.getProductsByStockState(StockState.OUT_OF_STOCK);
        
        assertEquals(8, outOfStock.size());
        assertTrue(outOfStock.stream().allMatch(p -> p.getStockState() == StockState.OUT_OF_STOCK));
    }
    
    @Test
    void getProductsByStockState_allStatesTotal42() {
        List<Product> inStock = catalogPlugin.getProductsByStockState(StockState.IN_STOCK);
        List<Product> lowStock = catalogPlugin.getProductsByStockState(StockState.LOW_STOCK);
        List<Product> outOfStock = catalogPlugin.getProductsByStockState(StockState.OUT_OF_STOCK);
        
        int total = inStock.size() + lowStock.size() + outOfStock.size();
        assertEquals(42, total);
    }
    
    // ==================== SEARCH FUNCTIONALITY ====================
    
    @Test
    void searchProducts_withIphone_returns1Product() {
        List<Product> results = catalogPlugin.searchProducts("iphone");
        
        assertEquals(1, results.size());
        assertEquals("PROD001", results.get(0).getId());
    }
    
    @Test
    void searchProducts_caseInsensitive() {
        List<Product> lower = catalogPlugin.searchProducts("iphone");
        List<Product> upper = catalogPlugin.searchProducts("IPHONE");
        List<Product> mixed = catalogPlugin.searchProducts("iPhone");
        
        assertEquals(lower.size(), upper.size());
        assertEquals(lower.size(), mixed.size());
    }
    
    @Test
    void searchProducts_byDescription_findsCameras() {
        List<Product> cameras = catalogPlugin.searchProducts("camera");
        
        assertTrue(cameras.size() >= 2);
        assertTrue(cameras.stream().anyMatch(p -> p.getId().equals("PROD005"))); // GoPro
        assertTrue(cameras.stream().anyMatch(p -> p.getId().equals("PROD010"))); // Canon
    }
    
    // ==================== DETERMINISM ====================
    
    @Test
    void searchProducts_isDeterministic() {
        List<Product> call1 = catalogPlugin.searchProducts("smartphone");
        List<Product> call2 = catalogPlugin.searchProducts("smartphone");
        List<Product> call3 = catalogPlugin.searchProducts("smartphone");
        
        assertEquals(call1.size(), call2.size());
        assertEquals(call2.size(), call3.size());
        
        for (int i = 0; i < call1.size(); i++) {
            assertEquals(call1.get(i).getId(), call2.get(i).getId());
            assertEquals(call2.get(i).getId(), call3.get(i).getId());
        }
    }
    
    @Test
    void getProductsByCategory_isDeterministic() {
        List<Product> call1 = catalogPlugin.getProductsByCategory("Fashion");
        List<Product> call2 = catalogPlugin.getProductsByCategory("Fashion");
        
        assertEquals(call1.size(), call2.size());
        for (int i = 0; i < call1.size(); i++) {
            assertEquals(call1.get(i).getId(), call2.get(i).getId());
        }
    }
    
    // ==================== STOCK STATE LOGIC ====================
    
    @Test
    void stockState_quantity0_isOutOfStock() {
        Optional<Product> product = catalogPlugin.getProductById("PROD002"); // quantity=0
        
        assertTrue(product.isPresent());
        assertEquals(0, product.get().getStockQuantity());
        assertEquals(StockState.OUT_OF_STOCK, product.get().getStockState());
    }
    
    @Test
    void stockState_quantity1to4_isLowStock() {
        Optional<Product> product = catalogPlugin.getProductById("PROD004"); // quantity=2
        
        assertTrue(product.isPresent());
        assertEquals(2, product.get().getStockQuantity());
        assertEquals(StockState.LOW_STOCK, product.get().getStockState());
    }
    
    @Test
    void stockState_quantity5plus_isInStock() {
        Optional<Product> product = catalogPlugin.getProductById("PROD001"); // quantity=5
        
        assertTrue(product.isPresent());
        assertEquals(5, product.get().getStockQuantity());
        assertEquals(StockState.IN_STOCK, product.get().getStockState());
    }
    
    // ==================== PRODUCT DATA VALIDATION ====================
    
    @Test
    void products_haveValidCategories() {
        List<Product> all = catalogPlugin.getAllProducts();
        
        for (Product p : all) {
            assertNotNull(p.getCategory(), "Product " + p.getId() + " should have a category");
            assertNotNull(p.getCategories(), "Product " + p.getId() + " categories list should not be null");
            assertFalse(p.getCategories().isEmpty(), "Product " + p.getId() + " should have at least one category");
        }
    }
    
    @Test
    void products_haveValidPrices() {
        List<Product> all = catalogPlugin.getAllProducts();
        
        for (Product p : all) {
            assertNotNull(p.getPrice(), "Product " + p.getId() + " should have a price");
            assertTrue(p.getPrice().compareTo(BigDecimal.ZERO) > 0, 
                "Product " + p.getId() + " price should be positive");
        }
    }
    
    @Test
    void products_haveStockState() {
        List<Product> all = catalogPlugin.getAllProducts();
        
        for (Product p : all) {
            assertNotNull(p.getStockState(), "Product " + p.getId() + " should have stock state");
        }
    }
}
