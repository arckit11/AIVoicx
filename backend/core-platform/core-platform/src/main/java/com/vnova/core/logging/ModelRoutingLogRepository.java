package com.vnova.core.logging;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ModelRoutingLogRepository extends R2dbcRepository<ModelRoutingLog, Long> {
    // We can add custom queries later if needed
}