package com.example.consumer.storage;

import com.example.consumer.model.LogLevel;
import com.example.consumer.model.StoredLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Simple in-memory store that keeps the newest logs. Swap for a DB/Elasticsearch in real life. */
@Component
public class LogStorage {

    private final int maxLogs;

    private final Deque<StoredLog> logs = new ConcurrentLinkedDeque<>();
    // ConcurrentLinkedDeque.size() walks the whole deque, so track the size separately
    private final AtomicInteger size = new AtomicInteger();
    private final Map<Integer, AtomicLong> perPartition = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> perThread = new ConcurrentHashMap<>();

    public LogStorage(@Value("${app.storage.max-logs:1000}") int maxLogs) {
        if (maxLogs < 1) throw new IllegalArgumentException("app.storage.max-logs must be >= 1");
        this.maxLogs = maxLogs;
    }

    public void save(StoredLog log) {
        logs.addFirst(log);
        if (size.incrementAndGet() > maxLogs && logs.pollLast() != null) {
            size.decrementAndGet();
        }
        perPartition.computeIfAbsent(log.partition(), p -> new AtomicLong()).incrementAndGet();
        perThread.computeIfAbsent(log.consumerThread(), t -> new AtomicLong()).incrementAndGet();
    }

    /** Newest first. {@code service} and {@code level} are optional filters. */
    public List<StoredLog> find(String service, LogLevel level, int limit) {
        return logs.stream()
                .filter(l -> service == null || service.equals(l.event().service()))
                .filter(l -> level == null || l.event().level() == level)
                .limit(Math.max(0, limit))
                .toList();
    }

    public Map<String, Object> stats() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("storedLogs", size.get());
        s.put("consumedPerPartition", new TreeMap<>(perPartition));
        s.put("consumedPerThread", new TreeMap<>(perThread));
        return s;
    }
}
