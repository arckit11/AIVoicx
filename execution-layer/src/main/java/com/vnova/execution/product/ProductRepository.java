package com.vnova.execution.product;

import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * In-memory product repository for simulation.
 */
@Repository
public class ProductRepository {

    private final List<Product> catalog = new ArrayList<>();

    public ProductRepository() {
        // Seed sample products
        catalog.add(new Product("P001", "Running Shoes", "Footwear", 129.99, "Lightweight running shoes"));
        catalog.add(new Product("P002", "Wireless Headphones", "Electronics", 79.99, "Noise-cancelling headphones"));
        catalog.add(new Product("P003", "Yoga Mat", "Fitness", 34.99, "Non-slip yoga mat"));
        catalog.add(new Product("P004", "Backpack", "Accessories", 59.99, "Water-resistant backpack"));
        catalog.add(new Product("P005", "Smartwatch", "Electronics", 199.99, "Fitness tracking smartwatch"));
    }

    public List<Product> search(String query) {
        if (query == null || query.isBlank()) {
            return List.copyOf(catalog);
        }
        String lowerQuery = query.toLowerCase();
        return catalog.stream()
                .filter(p -> p.getName().toLowerCase().contains(lowerQuery)
                        || p.getCategory().toLowerCase().contains(lowerQuery)
                        || p.getDescription().toLowerCase().contains(lowerQuery))
                .toList();
    }

    public Product findById(String id) {
        return catalog.stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .orElse(null);
    }
}
