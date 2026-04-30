package com.vnova.execution.commerce.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public class ProductSearchRequest {

    private String transcript;
    private String query;
    private String category;

    @Min(1)
    @Max(5)
    private Integer limit;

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
}
