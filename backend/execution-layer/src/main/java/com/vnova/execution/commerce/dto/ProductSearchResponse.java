package com.vnova.execution.commerce.dto;

import java.util.List;

public class ProductSearchResponse {

    private String transcript;
    private String query;
    private String category;
    private Integer limit;
    private Integer totalMatches;
    private List<ProductSearchResultItem> products;

    public String getTranscript() {
        return transcript;
    }

    public void setTranscript(String transcript) {
        this.transcript = transcript;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getLimit() {
        return limit;
    }

    public void setLimit(Integer limit) {
        this.limit = limit;
    }

    public Integer getTotalMatches() {
        return totalMatches;
    }

    public void setTotalMatches(Integer totalMatches) {
        this.totalMatches = totalMatches;
    }

    public List<ProductSearchResultItem> getProducts() {
        return products;
    }

    public void setProducts(List<ProductSearchResultItem> products) {
        this.products = products;
    }
}
