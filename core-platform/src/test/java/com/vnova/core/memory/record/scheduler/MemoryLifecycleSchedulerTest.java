package com.vnova.core.memory.record.scheduler;

import com.vnova.core.memory.record.service.MemoryRecordService;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemoryLifecycleSchedulerTest {

    @Test
    void invokesPurgeExpiredRecords() {
        MemoryRecordService service = mock(MemoryRecordService.class);
        when(service.purgeExpiredRecords()).thenReturn(Mono.just(2L));

        MemoryLifecycleScheduler scheduler = new MemoryLifecycleScheduler(service);
        scheduler.purgeExpiredRecords();

        verify(service, times(1)).purgeExpiredRecords();
    }
}
