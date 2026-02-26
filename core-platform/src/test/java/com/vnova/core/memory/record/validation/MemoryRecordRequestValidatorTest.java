package com.vnova.core.memory.record.validation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.memory.record.api.CreateMemoryRecordRequest;
import com.vnova.core.memory.record.config.MemoryRecordProperties;
import com.vnova.core.memory.record.exception.MemoryRecordValidationException;
import com.vnova.core.memory.record.model.MemoryNamespace;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemoryRecordRequestValidatorTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void resolvesDefaultTtlWhenNotProvided() {
        MemoryRecordProperties properties = new MemoryRecordProperties();
        properties.setDefaultTtlSeconds(600);
        MemoryRecordRequestValidator validator = new MemoryRecordRequestValidator(properties);
        assertEquals(600, validator.resolveTtl(null));
    }

    @Test
    void rejectsOutOfRangeTtl() throws Exception {
        MemoryRecordProperties properties = new MemoryRecordProperties();
        properties.setMinTtlSeconds(60);
        properties.setMaxTtlSeconds(120);
        MemoryRecordRequestValidator validator = new MemoryRecordRequestValidator(properties);

        CreateMemoryRecordRequest request = new CreateMemoryRecordRequest(
                null,
                "core",
                "agent",
                "session",
                null,
                "k1",
                mapper.readTree("{\"a\":1}"),
                10,
                Map.of(),
                "u1",
                null);

        assertThrows(MemoryRecordValidationException.class,
                () -> validator.validateCreate(request, new MemoryNamespace("core", "agent", "session", null)));
    }

    @Test
    void enforcesPageBounds() {
        MemoryRecordRequestValidator validator = new MemoryRecordRequestValidator(new MemoryRecordProperties());
        assertThrows(MemoryRecordValidationException.class, () -> validator.validatePage(-1, 10));
        assertThrows(MemoryRecordValidationException.class, () -> validator.validatePage(0, 0));
    }
}
