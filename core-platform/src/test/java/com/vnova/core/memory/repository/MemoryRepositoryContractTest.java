package com.vnova.core.memory.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.r2dbc.repository.Query;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryRepositoryContractTest {

    @Test
    void shouldExposeTenantScopedIdLookup() {
        boolean tenantScopedLookupExists = Arrays.stream(MemoryRepository.class.getMethods())
                .anyMatch(method -> method.getName().equals("findByIdAndTenantId")
                        && method.getParameterCount() == 2);

        assertTrue(tenantScopedLookupExists,
                "MemoryRepository must expose findByIdAndTenantId(id, tenantId)");
    }

    @Test
    void shouldNotExposeRawIdLookup() {
        boolean rawFindByIdExists = Arrays.stream(MemoryRepository.class.getMethods())
                .anyMatch(method -> method.getName().equals("findById")
                        && method.getParameterCount() == 1);

        assertFalse(rawFindByIdExists,
                "MemoryRepository must not expose raw findById(id) lookups");
    }

    @Test
    void shouldRequireTenantConstraintOnEveryCustomQuery() {
        Method[] queryMethods = Arrays.stream(MemoryRepository.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(Query.class))
                .toArray(Method[]::new);

        assertTrue(queryMethods.length > 0, "Expected at least one @Query method on MemoryRepository");

        for (Method method : queryMethods) {
            String query = method.getAnnotation(Query.class).value().toLowerCase(Locale.ROOT);
            assertTrue(query.contains("tenant_id = :tenantid"),
                    "Unsafe @Query detected on method " + method.getName() + ": " + query);
        }
    }
}
