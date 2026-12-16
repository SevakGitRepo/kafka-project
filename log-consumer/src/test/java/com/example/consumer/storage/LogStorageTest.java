package com.example.consumer.storage;

import com.example.consumer.model.LogEvent;
import com.example.consumer.model.LogLevel;
import com.example.consumer.model.StoredLog;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LogStorageTest {

    private static StoredLog stored(String svc, LogLevel level, int partition, long offset) {
        return new StoredLog(new LogEvent("id-" + offset, svc, level, "m", Instant.now()),
                partition, offset, "thread-" + partition, Instant.now());
    }

    @Test
    void keepsOnlyNewestLogsUpToMax() {
        LogStorage storage = new LogStorage(3);
        for (int i = 0; i < 5; i++) storage.save(stored("a", LogLevel.INFO, 0, i));

        assertThat(storage.find(null, null, 10)).extracting(StoredLog::offset).containsExactly(4L, 3L, 2L);
        assertThat(storage.stats().get("storedLogs")).isEqualTo(3);
    }

    @Test
    void filtersByServiceAndLevelAndLimit() {
        LogStorage storage = new LogStorage(100);
        storage.save(stored("a", LogLevel.ERROR, 0, 1));
        storage.save(stored("b", LogLevel.ERROR, 1, 2));
        storage.save(stored("a", LogLevel.INFO, 0, 3));
        storage.save(stored("a", LogLevel.ERROR, 0, 4));

        assertThat(storage.find("a", LogLevel.ERROR, 10)).extracting(StoredLog::offset).containsExactly(4L, 1L);
        assertThat(storage.find("a", null, 1)).extracting(StoredLog::offset).containsExactly(4L);
        assertThat(storage.find(null, null, 0)).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void countsPerPartitionEvenAfterEviction() {
        LogStorage storage = new LogStorage(1);
        storage.save(stored("a", LogLevel.INFO, 0, 1));
        storage.save(stored("b", LogLevel.INFO, 2, 2));
        storage.save(stored("b", LogLevel.INFO, 2, 3));

        Map<Integer, ?> perPartition = (Map<Integer, ?>) storage.stats().get("consumedPerPartition");
        assertThat(perPartition.get(0).toString()).isEqualTo("1");
        assertThat(perPartition.get(2).toString()).isEqualTo("2");
    }
}
