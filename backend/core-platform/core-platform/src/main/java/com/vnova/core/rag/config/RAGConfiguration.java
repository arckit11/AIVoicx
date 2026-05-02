package com.vnova.core.rag.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * RAG Module Configuration
 * 
 * Enables component scanning for RAG service, repository, and related beans
 */
@Configuration
@ComponentScan(basePackages = {
    "com.vnova.core.rag.service",
    "com.vnova.core.rag.repository"
})
public class RAGConfiguration {

}
