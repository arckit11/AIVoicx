package com.vnova.core.memory.record.api;

import com.vnova.core.memory.record.service.MemoryRecordService;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * REST API for deterministic memory/context operations.
 */
@RestController
@Validated
@RequestMapping("/memory")
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MemoryRecordController {

    private final MemoryRecordService memoryRecordService;

    public MemoryRecordController(MemoryRecordService memoryRecordService) {
        this.memoryRecordService = memoryRecordService;
    }

    @GetMapping("/{namespace}/{key}")
    public Mono<ResponseEntity<MemoryRecordResponse>> getMemory(
            @PathVariable String namespace,
            @PathVariable String key,
            @RequestParam(required = false) Long version) {
        return memoryRecordService.get(namespace, key, version)
                .map(ResponseEntity::ok);
    }

    @GetMapping
    public Mono<ResponseEntity<MemoryRecordQueryResponse>> queryMemory(
            @RequestParam String namespace,
            @RequestParam(required = false) String agent,
            @RequestParam(required = false) String session,
            @RequestParam(required = false) Long version,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return memoryRecordService.query(namespace, agent, session, version, page, size)
                .map(ResponseEntity::ok);
    }

    @GetMapping("/history/{namespace}/{key}")
    public Flux<MemoryRecordResponse> history(
            @PathVariable String namespace,
            @PathVariable String key,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return memoryRecordService.history(namespace, key, page, size);
    }

    @PostMapping
    public Mono<ResponseEntity<MemoryRecordResponse>> createMemory(
            @Valid @RequestBody CreateMemoryRecordRequest request) {
        return memoryRecordService.create(request)
                .map(response -> ResponseEntity.status(201).body(response));
    }

    @PutMapping("/{namespace}/{key}")
    public Mono<ResponseEntity<MemoryRecordResponse>> updateMemory(
            @PathVariable String namespace,
            @PathVariable String key,
            @Valid @RequestBody UpdateMemoryRecordRequest request) {
        return memoryRecordService.update(namespace, key, request)
                .map(ResponseEntity::ok);
    }

    @DeleteMapping("/{namespace}/{key}")
    public Mono<ResponseEntity<MemoryRecordResponse>> deleteMemory(
            @PathVariable String namespace,
            @PathVariable String key,
            @RequestParam Long expectedVersion,
            @RequestParam(required = false) String deletedBy,
            @RequestParam(required = false) String reason) {
        return memoryRecordService.softDelete(namespace, key, expectedVersion, deletedBy, reason)
                .map(ResponseEntity::ok);
    }

    @PostMapping("/rollback/{namespace}/{key}")
    public Mono<ResponseEntity<MemoryRecordResponse>> rollbackMemory(
            @PathVariable String namespace,
            @PathVariable String key,
            @Valid @RequestBody RollbackMemoryRecordRequest request) {
        return memoryRecordService.rollback(namespace, key, request)
                .map(ResponseEntity::ok);
    }
}
