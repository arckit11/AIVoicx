package com.vnova.execution.commerce.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.dto.ProductSearchRequest;
import com.vnova.execution.commerce.dto.ProductSearchResponse;
import com.vnova.execution.commerce.dto.ProductSearchResultItem;
import com.vnova.execution.plugin.ProductExecutionGateway;
import com.vnova.execution.plugin.model.Product;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class ProductSearchService {

    private static final int DEFAULT_LIMIT = 5;

    private final ProductExecutionGateway productExecutionGateway;

    public ProductSearchService(ProductExecutionGateway productExecutionGateway) {
        this.productExecutionGateway = productExecutionGateway;
    }

    public Mono<ProductSearchResponse> search(ProductSearchRequest request) {
        String query = firstNonBlank(request.getQuery(), request.getTranscript());
        String category = normalize(request.getCategory());
        int limit = request.getLimit() == null ? DEFAULT_LIMIT : request.getLimit();

        Flux<Product> productFlux = query == null
                ? productExecutionGateway.getAllProducts()
                : productExecutionGateway.searchProducts(query);

        if (category != null) {
            productFlux = productFlux.filter(product -> category.equalsIgnoreCase(product.getCategory()));
        }

        return productFlux
                .filter(Objects::nonNull)
                .distinct(Product::getId)
                .take(limit)
                .map(this::toSearchResultItem)
                .collectList()
                .map(products -> buildResponse(request, query, category, limit, products));
    }

    private ProductSearchResponse buildResponse(
            ProductSearchRequest request,
            String query,
            String category,
            int limit,
            List<ProductSearchResultItem> products) {
        ProductSearchResponse response = new ProductSearchResponse();
        response.setTranscript(normalize(request.getTranscript()));
        response.setQuery(query);
        response.setCategory(category);
        response.setLimit(limit);
        response.setTotalMatches(products.size());
        response.setProducts(products);
        return response;
    }

    private ProductSearchResultItem toSearchResultItem(Product product) {
        ProductSearchResultItem item = new ProductSearchResultItem();
        item.setId(product.getId());
        item.setName(product.getName());
        item.setCategory(product.getCategory());
        item.setPrice(product.getPrice());
        item.setCurrency(product.getCurrency());
        item.setAvailability(product.getStockState() == null ? "UNKNOWN" : product.getStockState().name());
        item.setStockQuantity(product.getStockQuantity());
        item.setDescription(product.getDescription());
        return item;
    }

    private String firstNonBlank(String first, String second) {
        String normalizedFirst = normalize(first);
        return normalizedFirst != null ? normalizedFirst : normalize(second);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
