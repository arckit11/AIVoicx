package com.vnova.core.memory.entity;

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
class ConversationTurnEntityEncryptionIT {
    @Autowired
    private ConversationTurnEntityRepository repository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void savesAndDecryptsContent() {
        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setTurnId("turn1");
        entity.setTenantId("tenantB");
        entity.setSessionId("sess3");
        entity.setRole("user");
        entity.setTurnType("message");
        entity.setContent("hello-world");
        entity.setCreatedAt(java.time.Instant.now());
        repository.save(entity);
        ConversationTurnEntity loaded = repository.findById("turn1").orElseThrow();
        assertThat(loaded.getContent()).isEqualTo("hello-world");
    }

    @Test
    void rawDbValueIsEncrypted() {
        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setTurnId("turn2");
        entity.setTenantId("tenantB");
        entity.setSessionId("sess4");
        entity.setRole("user");
        entity.setTurnType("message");
        entity.setContent("super-secret");
        entity.setCreatedAt(java.time.Instant.now());
        repository.save(entity);
        String raw = (String) entityManager.createNativeQuery("SELECT content FROM conversation_turns WHERE turn_id = 'turn2'").getSingleResult();
        assertThat(raw).isNotEqualTo("super-secret");
        assertThat(raw).doesNotContain("super-secret");
        assertThat(raw).matches("^[A-Za-z0-9+/=]+$");
    }
}
