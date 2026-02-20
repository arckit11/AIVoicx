package com.vnova.execution.simulator;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.execution.product.Product;
import com.vnova.execution.product.ProductRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SearchProductHandler {

    private final ProductRepository productRepository;

    public SearchProductHandler(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public ExecutionResponse handle(ExecutionRequest request) {
        String query = (String) request.payload().getOrDefault("query", "");
        List<Product> results = productRepository.search(query);
        return ExecutionResponse.success(
                "Found " + results.size() + " products",
                Map.of("products", results)
        );
    }
}
