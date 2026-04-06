package com.vnova.llm.prompt;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * An in-memory implementation of the {@link PromptTemplateRegistry} using a
 * {@link ConcurrentHashMap}.
 * This implementation is thread-safe and suitable for single-node deployments.
 */
public class InMemoryPromptTemplateRegistry implements PromptTemplateRegistry {

    private final ConcurrentMap<String, PromptTemplate> templates = new ConcurrentHashMap<>();

    @Override
    public void save(PromptTemplate template) {
        if (template == null) {
            throw new IllegalArgumentException("Template cannot be null");
        }
        templates.put(template.getTemplateId(), template);
    }

    @Override
    public Optional<PromptTemplate> findById(String templateId) {
        if (templateId == null || templateId.trim().isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(templates.get(templateId));
    }

    @Override
    public PromptTemplate getById(String templateId) throws PromptTemplateNotFoundException {
        return findById(templateId)
                .orElseThrow(() -> new PromptTemplateNotFoundException(templateId));
    }

    @Override
    public void delete(String templateId) {
        if (templateId != null && !templateId.trim().isEmpty()) {
            templates.remove(templateId);
        }
    }

    @Override
    public List<PromptTemplate> findAll() {
        return new ArrayList<>(templates.values());
    }
}
