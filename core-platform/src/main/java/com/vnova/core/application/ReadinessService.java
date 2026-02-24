package com.vnova.core.application;

import com.vnova.core.api.dto.ReadinessResponse;
import com.vnova.core.bootstrap.BootContext;
import com.vnova.core.bootstrap.CoreStartupOrchestrator;
import org.springframework.boot.info.BuildProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * Service to aggregate various readiness checks for the platform.
 */
@Service
public class ReadinessService {

    private final CoreStartupOrchestrator startupOrchestrator;
    private final JdbcTemplate jdbcTemplate;
    private final Optional<BuildProperties> buildProperties;

    public ReadinessService(CoreStartupOrchestrator startupOrchestrator,
            JdbcTemplate jdbcTemplate,
            Optional<BuildProperties> buildProperties) {
        this.startupOrchestrator = startupOrchestrator;
        this.jdbcTemplate = jdbcTemplate;
        this.buildProperties = buildProperties;
    }

    /**
     * Checks if the platform is ready to accept traffic.
     * 
     * @return ReadinessResponse containing status and details.
     */
    public ReadinessResponse checkReadiness() {
        if (!startupOrchestrator.isSystemReady()) {
            return buildResponse(ReadinessResponse.NOT_READY, "Startup sequence incomplete");
        }

        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        } catch (Exception ex) {
            return buildResponse(ReadinessResponse.NOT_READY, "Database unreachable: " + ex.getMessage());
        }

        return buildResponse(ReadinessResponse.READY, null);
    }

    private ReadinessResponse buildResponse(String status, String reason) {
        String version = buildProperties.map(BuildProperties::getVersion).orElse("unknown");
        return new ReadinessResponse(
                status,
                version,
                Instant.now(),
                BootContext.getBootId(),
                reason);
    }
}
