package com.vnova.core.config;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Explicit JDBC DataSource configuration.
 * 
 * Required because R2DBC auto-creates a ConnectionFactory, which prevents
 * the default DataSourceAutoConfiguration from creating a JDBC DataSource.
 * This bean is needed for:
 * - Flyway database migrations
 * - JPA/Hibernate
 * - JDBC operations
 */
@Configuration
public class JdbcDataSourceConfig {

    /**
     * Create HikariDataSource for JDBC operations.
     * This fills the gap left by DataSourceAutoConfiguration when R2DBC is present.
     */
    @Bean
    @ConditionalOnMissingBean(DataSource.class)
    public DataSource dataSource(Environment env) {
        HikariConfig config = new HikariConfig();
        
        // Read from environment/application.yml
        String url = env.getProperty("spring.datasource.url");
        String username = env.getProperty("spring.datasource.username");
        String password = env.getProperty("spring.datasource.password");
        
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(5);
        
        // PostgreSQL-specific: don't set serverTimezone, as it's MySQL-specific
        // PostgreSQL uses server-side timezone handling
        config.addDataSourceProperty("sslmode", "disable");
        
        return new HikariDataSource(config);
    }
}
