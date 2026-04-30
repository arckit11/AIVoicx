package com.vnova.execution.plugin.impl;

import java.util.List;

import org.springframework.stereotype.Component;

import com.vnova.execution.plugin.ProductCatalogPlugin;
import com.vnova.execution.plugin.data.DatabaseProductEntity;
import com.vnova.execution.plugin.data.DatabaseProductRepository;
import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component("databaseProductCatalogPlugin")
public class DatabaseProductCatalogPlugin implements ProductCatalogPlugin {

    private final DatabaseProductRepository repository;

    public DatabaseProductCatalogPlugin(DatabaseProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public Flux<Product> getAllProducts() {
        return repository.findAllProducts().map(this::toProduct);
    }

    @Override
    public Mono<Product> getProductById(String productId) {
        return repository.findProductById(productId).map(this::toProduct);
    }

    @Override
    public Flux<Product> getProductsByCategory(String category) {
        return repository.findProductsByCategory(category).map(this::toProduct);
    }

    @Override
    public Flux<Product> getProductsByCategoryMulti(String category) {
        return getProductsByCategory(category);
    }

    @Override
    public Flux<Product> searchProducts(String query) {
        String normalizedQuery = query == null ? "" : query.trim();
        if (normalizedQuery.isEmpty()) {
            return getAllProducts();
        }
        return repository.searchProducts(normalizedQuery).map(this::toProduct);
    }

    @Override
    public Flux<Product> getProductsByStockState(StockState stockState) {
        return repository.findProductsByStockState(stockState).map(this::toProduct);
    }

    private Product toProduct(DatabaseProductEntity entity) {
        Product product = new Product();
        product.setId(entity.getId());
        product.setName(entity.getName());
        product.setCategory(entity.getCategory());
        product.setCategories(entity.getCategory() == null ? List.of() : List.of(entity.getCategory()));
        product.setPrice(entity.getPrice());
        product.setDescription(entity.getDescription());
        product.setCurrency("INR");
        product.setStockQuantity(entity.getStockQuantity() == null ? 0 : entity.getStockQuantity());
        product.setStockState(entity.getStockState());
        return product;
    }
}
