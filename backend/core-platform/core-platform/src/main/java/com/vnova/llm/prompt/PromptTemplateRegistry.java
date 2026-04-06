package com.vnova.llm.prompt;

import java.util.List;
import java.util.Optional;

/**
 * Interface defining the operations for storing and retrieving
 * {@link PromptTemplate}s.
 */
public interface PromptTemplateRegistry {

    /**
     * Saves a prompt template to the registry.
     * If a template with the same ID already exists, it will be overwritten.
     *
     * @param template the template to save
     * @throws IllegalArgumentException if the template is null
     */
    void save(PromptTemplate template);

    /**
     * Retrieves a prompt template by its ID.
     *
     * @param templateId the ID of the template to retrieve
     * @return an Optional containing the template if found, or empty if not found
     */
    Optional<PromptTemplate> findById(String templateId);

    /**
     * Retrieves a prompt template by its ID, throwing an exception if not found.
     *
     * @param templateId the ID of the template to retrieve
     * @return the prompt template
     * @throws PromptTemplateNotFoundException if the template is not found
     */
    PromptTemplate getById(String templateId) throws PromptTemplateNotFoundException;

    /**
     * Deletes a prompt template from the registry by its ID.
     *
     * @param templateId the ID of the template to delete
     */
    void delete(String templateId);

    /**
     * Retrieves all prompt templates stored in the registry.
     *
     * @return a list of all prompt templates
     */
    List<PromptTemplate> findAll();
}
