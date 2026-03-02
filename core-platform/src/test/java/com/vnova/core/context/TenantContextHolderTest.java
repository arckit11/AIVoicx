package com.vnova.core.context;

import com.vnova.core.exception.TenantContextMissingException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TenantContextHolderTest {

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void shouldStoreAndRetrieveContext() {
        TenantContextHolder.set(new TenantContext("tenant1", "session1"));
        assertEquals("tenant1", TenantContextHolder.getTenantId());
        assertEquals("session1", TenantContextHolder.getSessionId());
    }

    @Test
    void shouldThrowTenantContextMissingExceptionWhenNotSet() {
        assertThrows(TenantContextMissingException.class, TenantContextHolder::getContext);
        assertThrows(TenantContextMissingException.class, TenantContextHolder::getTenantId);
        assertThrows(TenantContextMissingException.class, TenantContextHolder::getSessionId);
    }

    @Test
    void shouldClearContext() {
        TenantContextHolder.set(new TenantContext("tenant1", "session1"));
        TenantContextHolder.clear();
        assertThrows(TenantContextMissingException.class, TenantContextHolder::getContext);
    }
}
