package com.vnova.core.memory.record.cache;

import com.vnova.core.memory.record.config.MemoryRecordProperties;
import com.vnova.core.memory.record.model.MemoryRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight cache for hot memory reads.
 */
@Component
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MemoryReadCache {

    private final int maxEntries;
    private final long ttlSeconds;

    private final Map<String, CacheEntry> entries = new ConcurrentHashMap<>();

    public MemoryReadCache(MemoryRecordProperties properties) {
        this.maxEntries = properties.getCacheMaxEntries();
        this.ttlSeconds = properties.getCacheTtlSeconds();
    }

    public MemoryRecord get(String namespace, String key, Long version) {
        CacheEntry entry = entries.get(cacheKey(namespace, key, version));
        if (entry == null) {
            return null;
        }
        if (entry.expiresAt().isBefore(Instant.now())) {
            entries.remove(cacheKey(namespace, key, version));
            return null;
        }
        return entry.record();
    }

    public void put(MemoryRecord record, Long versionOverride) {
        evictIfNeeded();
        Instant expiresAt = Instant.now().plusSeconds(ttlSeconds);
        entries.put(cacheKey(record.namespace(), record.key(), versionOverride), new CacheEntry(record, expiresAt));
    }

    public void invalidate(String namespace, String key) {
        String prefix = namespace + "|" + key + "|";
        for (String cacheKey : new ArrayList<>(entries.keySet())) {
            if (cacheKey.startsWith(prefix)) {
                entries.remove(cacheKey);
            }
        }
    }

    private void evictIfNeeded() {
        if (entries.size() < maxEntries) {
            return;
        }
        String firstKey = entries.keySet().stream().findFirst().orElse(null);
        if (firstKey != null) {
            entries.remove(firstKey);
        }
    }

    private String cacheKey(String namespace, String key, Long version) {
        String suffix = version == null ? "latest" : version.toString();
        return namespace + "|" + key + "|" + suffix;
    }

    private record CacheEntry(MemoryRecord record, Instant expiresAt) {
    }
}
