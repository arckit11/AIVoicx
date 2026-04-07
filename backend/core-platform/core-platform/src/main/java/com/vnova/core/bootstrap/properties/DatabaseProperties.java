package com.vnova.core.bootstrap.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Validated configuration properties for the database connection.
 * Extends Spring's default datasource properties with strict fail-fast
 * validation.
 */
@ConfigurationProperties(prefix = "spring.datasource")
@Validated
public class DatabaseProperties {

    @NotBlank(message = "spring.datasource.password must not be blank")
    private String password;

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String toString() {
        return "DatabaseProperties{" +
                "password='******'" +
                '}';
    }
}
