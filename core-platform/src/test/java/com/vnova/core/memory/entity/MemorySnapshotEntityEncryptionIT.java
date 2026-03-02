package com.vnova.core.memory.entity;

import com.vnova.core.security.EncryptionProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import static org.assertj.core.api.Assertions.*;

import com.vnova.core.CorePlatformApplication;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = CorePlatformApplication.class)
@TestPropertySource(properties = {
    "data.protection.encryption-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
})
class MemorySnapshotEntityEncryptionIT {
    @Autowired
    private MemorySnapshotEntityRepository repository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void savesAndDecryptsContextJson() {
        MemorySnapshotEntity entity = new MemorySnapshotEntity();
        entity.setSnapshotId("snap1");
        entity.setTenantId("tenantA");
        entity.setSessionId("sess1");
        entity.setContextJson("{" + "\"foo\":\"bar\"}" );
        entity.setCreatedAt(java.time.Instant.now());
        repository.save(entity);
        MemorySnapshotEntity loaded = repository.findById("snap1").orElseThrow();
        assertThat(loaded.getContextJson()).isEqualTo("{" + "\"foo\":\"bar\"}" );
    }

    @Test
    void rawDbValueIsEncrypted() {
        MemorySnapshotEntity entity = new MemorySnapshotEntity();
        entity.setSnapshotId("snap2");
        entity.setTenantId("tenantA");
        entity.setSessionId("sess2");
        entity.setContextJson("sensitive-data");
        entity.setCreatedAt(java.time.Instant.now());
        repository.save(entity);
        String raw = (String) entityManager.createNativeQuery("SELECT context_json FROM memory_snapshots WHERE snapshot_id = 'snap2'").getSingleResult();
        assertThat(raw).isNotEqualTo("sensitive-data");
        assertThat(raw).doesNotContain("sensitive-data");
        assertThat(raw).matches("^[A-Za-z0-9+/=]+$");
    }
}
