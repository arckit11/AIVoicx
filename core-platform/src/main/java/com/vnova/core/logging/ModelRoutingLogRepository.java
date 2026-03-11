package com.vnova.logging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ModelRoutingLogRepository extends JpaRepository<ModelRoutingLog, Long> {
    // We can add custom queries later if needed
}