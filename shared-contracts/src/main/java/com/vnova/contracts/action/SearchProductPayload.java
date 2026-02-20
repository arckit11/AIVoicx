package com.vnova.contracts.action;

import java.util.List;

/**
 * Payload for the SEARCH_PRODUCT action.
 */
public record SearchProductPayload(
        String query,
        String category,
        List<String> filters,
        int maxResults
) {
    public SearchProductPayload {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be blank");
        }
        if (filters == null) {
            filters = List.of();
        }
        if (maxResults <= 0) {
            maxResults = 10;
        }
    }
}
