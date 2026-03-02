package com.vnova.core.memory.entity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;
import java.util.ArrayList;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

import com.vnova.core.CorePlatformApplication;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = CorePlatformApplication.class)
@TestPropertySource(properties = {
    "data.protection.encryption-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
})
class EncryptionPerformanceIT {
    @Autowired
    private ConversationTurnEntityRepository repository;

    @Test
    void performanceSanityCheck() {
        List<ConversationTurnEntity> turns = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            ConversationTurnEntity entity = new ConversationTurnEntity();
            entity.setTurnId("turn_perf_" + i);
            entity.setTenantId("tenantPerf");
            entity.setSessionId("sessPerf");
            entity.setRole("user");
            entity.setTurnType("message");
            entity.setContent("perf-test-" + i);
            entity.setCreatedAt(java.time.Instant.now());
            turns.add(entity);
        }
        long start = System.currentTimeMillis();
        repository.saveAll(turns);
        List<ConversationTurnEntity> loaded = repository.findByTenantId("tenantPerf");
        long end = System.currentTimeMillis();
        assertThat(loaded).hasSize(100);
        assertThat(end - start).isLessThan(5000); // 5 seconds for 100 records
    }
}
