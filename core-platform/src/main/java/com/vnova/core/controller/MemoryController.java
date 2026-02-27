package com.vnova.core.controller;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.service.MemoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Controller for retrieving conversation memory snapshots.
 */
@RestController
@RequestMapping("/internal/memory")
public class MemoryController {

    private static final Logger log = LoggerFactory.getLogger(MemoryController.class);

    private final MemoryService memoryService;

    public MemoryController(MemoryService memoryService) {
        this.memoryService = memoryService;
    }

    /**
     * Retrieve a memory snapshot for the given session ID.
     * Uses boundedElastic scheduler as MemoryService calls are blocking (JPA).
     *
     * @param sessionId The session ID to retrieve history for
     * @return A Mono containing the MemorySnapshot
     */
    @GetMapping("/{sessionId}")
    public Mono<MemorySnapshot> getMemorySnapshot(@PathVariable String sessionId) {
        log.info("Retrieving memory snapshot for session: {}", sessionId);

        return Mono.fromCallable(() -> memoryService.loadSnapshot(sessionId))
                .subscribeOn(Schedulers.boundedElastic());
        return memoryService.loadSnapshot(sessionId);
    }
}
