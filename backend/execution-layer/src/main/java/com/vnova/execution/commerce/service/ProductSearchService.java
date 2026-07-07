package com.vnova.execution.commerce.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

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
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");

    private final ProductExecutionGateway productExecutionGateway;

    public ProductSearchService(ProductExecutionGateway productExecutionGateway) {
        this.productExecutionGateway = productExecutionGateway;
    }

    public Mono<ProductSearchResponse> search(ProductSearchRequest request) {
        String query = deriveSearchQuery(request);
        String category = normalize(request.getCategory());
        BigDecimal minPrice = request.getMinPrice();
        BigDecimal maxPrice = request.getMaxPrice();
        int limit = request.getLimit() == null ? DEFAULT_LIMIT : request.getLimit();

        Flux<Product> productFlux = query == null
                ? productExecutionGateway.getAllProducts()
                : productExecutionGateway.searchProducts(query);

        if (category != null) {
            productFlux = productFlux.filter(product -> category.equalsIgnoreCase(product.getCategory()));
        }

        if (minPrice != null) {
            productFlux = productFlux.filter(product -> product.getPrice() != null && product.getPrice().compareTo(minPrice) >= 0);
        }

        if (maxPrice != null) {
            productFlux = productFlux.filter(product -> product.getPrice() != null && product.getPrice().compareTo(maxPrice) <= 0);
        }

        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            return Mono.just(buildResponse(request, query, category, limit, List.of()));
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

    private String deriveSearchQuery(ProductSearchRequest request) {
        String explicitQuery = normalize(request.getQuery());
        if (explicitQuery != null) {
            return sanitizeSearchQuery(explicitQuery);
        }

        return sanitizeSearchQuery(request.getTranscript());
    }

    private String sanitizeSearchQuery(String value) {
        String normalized = normalize(value);
        if (normalized == null) {
            return null;
        }

        String sanitized = normalized.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", " ")
                .replaceAll("^(show|find|search|browse|look for|looking for|get|give me|need|want|please)\\s+", "")
                .replaceAll("^(me|all|some|the)\\s+", "")
                .replaceAll("\\s+(products|product|items|item)$", "")
                .trim();

        sanitized = MULTI_SPACE.matcher(sanitized).replaceAll(" ");
        return sanitized.isEmpty() ? normalized : sanitized;
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
