package com.vnova.core.memory.entity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;
import static org.assertj.core.api.Assertions.*;

import com.vnova.core.CorePlatformApplication;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = CorePlatformApplication.class)
@TestPropertySource(properties = {
    "data.protection.encryption-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
})
class TenantIsolationEncryptionIT {
    @Autowired
    private ConversationTurnEntityRepository conversationRepo;
    @Autowired
    private MemorySnapshotEntityRepository memoryRepo;

    @Test
    void tenantFilteringWorksWithEncryption() {
        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setTurnId("turn3");
        entity.setTenantId("tenantC");
        entity.setSessionId("sess5");
        entity.setRole("user");
        entity.setTurnType("message");
        entity.setContent("tenant-specific");
        entity.setCreatedAt(java.time.Instant.now());
        conversationRepo.save(entity);
        assertThat(conversationRepo.findByTenantId("tenantC")).extracting("content").contains("tenant-specific");
        assertThat(conversationRepo.findByTenantId("tenantD")).isEmpty();
    }
}
