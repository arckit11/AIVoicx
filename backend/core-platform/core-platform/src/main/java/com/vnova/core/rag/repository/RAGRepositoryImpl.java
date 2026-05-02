package com.vnova.core.rag.repository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

/**
 * RAG Repository Implementation
 * 
 * Queries PostgreSQL for:
 * - Products matching query keywords
 * - Conversation history
 * - User preferences
 */
@Repository
public class RAGRepositoryImpl implements RAGRepository {

    private static final Logger log = LoggerFactory.getLogger(RAGRepositoryImpl.class);

    private final DatabaseClient databaseClient;

    public RAGRepositoryImpl(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<List<String>> findRelevantProducts(UUID tenantId, String query) {
        // Use PostgreSQL full-text search or keyword matching
        String sql = """
            SELECT name, description, price::TEXT
            FROM commerce_schema.product
            WHERE tenant_id = :tenantId
              AND (name ILIKE :query OR description ILIKE :query)
            ORDER BY CASE 
                WHEN name ILIKE :exactQuery THEN 0
                WHEN name ILIKE :query THEN 1
                ELSE 2
            END
            LIMIT 5
            """;

        String queryPattern = "%" + query + "%";
        String exactPattern = query;

        return databaseClient.sql(sql)
            .bind("tenantId", tenantId)
            .bind("query", queryPattern)
            .bind("exactQuery", exactPattern)
            .map(row -> String.format(
                "Product: %s - $%.2f - %s",
                row.get("name"),
                Double.parseDouble((String) row.get("price")),
                row.get("description")
            ))
            .all()
            .collectList()
            .doOnNext(products -> log.debug("[RAG] Found {} relevant products", products.size()))
            .onErrorResume(ex -> {
                log.warn("[RAG] Error retrieving products", ex);
                return Mono.just(List.of());
            });
    }

    @Override
    public Mono<List<String>> findSessionHistory(UUID tenantId, UUID sessionId) {
        // Retrieve recent conversation turns
        String sql = """
            SELECT role, content, created_at
            FROM conversation_turns
            WHERE tenant_id = :tenantId
              AND session_id = :sessionId
            ORDER BY created_at DESC
            LIMIT 10
            """;

        return databaseClient.sql(sql)
            .bind("tenantId", tenantId)
            .bind("sessionId", sessionId)
            .map(row -> String.format(
                "%s: %s",
                row.get("role"),
                row.get("content")
            ))
            .all()
            .collectList()
            .map(list -> list.stream()
                .sorted((a, b) -> b.compareTo(a)) // Reverse to chronological order
                .limit(5) // Last 5 turns
                .collect(Collectors.toList()))
            .doOnNext(history -> log.debug("[RAG] Retrieved {} conversation turns", history.size()))
            .onErrorResume(ex -> {
                log.warn("[RAG] Error retrieving conversation history", ex);
                return Mono.just(List.of());
            });
    }

    @Override
    public Mono<List<String>> findUserMemory(UUID tenantId, String userId) {
        // Retrieve user preferences from user_memory table
        String sql = """
            SELECT memory_type, memory_data::TEXT
            FROM user_memory
            WHERE tenant_id = :tenantId
              AND user_id = (
                SELECT id FROM users 
                WHERE tenant_id = :tenantId AND external_id = :userId
              )
            LIMIT 5
            """;

        return databaseClient.sql(sql)
            .bind("tenantId", tenantId)
            .bind("userId", userId)
            .map(row -> String.format(
                "%s: %s",
                row.get("memory_type"),
                row.get("memory_data")
            ))
            .all()
            .collectList()
            .doOnNext(memory -> log.debug("[RAG] Retrieved {} user memory items", memory.size()))
            .onErrorResume(ex -> {
                log.warn("[RAG] Error retrieving user memory", ex);
                return Mono.just(List.of());
            });
    }
}
