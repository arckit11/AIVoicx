package com.vnova.llm.prompt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PromptTemplateRegistryTest {

    private PromptTemplateRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new InMemoryPromptTemplateRegistry();
    }

    @Test
    void saveAndFindById_ShouldRetrieveTemplate() {
        PromptTemplate template = new PromptTemplate("test-1", "Template {{var}}");
        registry.save(template);

        Optional<PromptTemplate> result = registry.findById("test-1");

        assertTrue(result.isPresent());
        assertEquals("test-1", result.get().getTemplateId());
        assertEquals("Template {{var}}", result.get().getTemplateText());
    }

    @Test
    void save_NullTemplate_ShouldThrowException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            registry.save(null);
        });
        assertEquals("Template cannot be null", exception.getMessage());
    }

    @Test
    void findById_MissingId_ShouldReturnEmpty() {
        Optional<PromptTemplate> result = registry.findById("missing-id");
        assertFalse(result.isPresent());
    }

    @Test
    void getById_ExistingId_ShouldReturnTemplate() {
        PromptTemplate template = new PromptTemplate("test-1", "Template {{var}}");
        registry.save(template);

        PromptTemplate result = registry.getById("test-1");

        assertNotNull(result);
        assertEquals("test-1", result.getTemplateId());
    }

    @Test
    void getById_MissingId_ShouldThrowNotFoundException() {
        PromptTemplateNotFoundException exception = assertThrows(PromptTemplateNotFoundException.class, () -> {
            registry.getById("missing-id");
        });
        assertEquals("Prompt template not found for ID: 'missing-id'", exception.getMessage());
    }

    @Test
    void delete_ExistingTemplate_ShouldRemoveIt() {
        PromptTemplate template = new PromptTemplate("test-1", "Template {{var}}");
        registry.save(template);
        assertTrue(registry.findById("test-1").isPresent());

        registry.delete("test-1");

        assertFalse(registry.findById("test-1").isPresent());
    }

    @Test
    void findAll_ShouldReturnAllSavedTemplates() {
        registry.save(new PromptTemplate("test-1", "Text 1"));
        registry.save(new PromptTemplate("test-2", "Text 2"));
        registry.save(new PromptTemplate("test-3", "Text 3"));

        List<PromptTemplate> all = registry.findAll();

        assertEquals(3, all.size());
        assertTrue(all.stream().anyMatch(t -> t.getTemplateId().equals("test-1")));
        assertTrue(all.stream().anyMatch(t -> t.getTemplateId().equals("test-2")));
        assertTrue(all.stream().anyMatch(t -> t.getTemplateId().equals("test-3")));
    }

    @Test
    void save_DuplicateId_ShouldOverwrite() {
        PromptTemplate original = new PromptTemplate("test-1", "Original Text");
        registry.save(original);

        PromptTemplate updated = new PromptTemplate("test-1", "Updated Text");
        registry.save(updated);

        PromptTemplate result = registry.getById("test-1");
        assertEquals("Updated Text", result.getTemplateText());
        assertEquals(1, registry.findAll().size());
    }
}
