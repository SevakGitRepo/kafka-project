package com.example.consumer.storage;

import com.example.consumer.model.LogLevel;
import com.example.consumer.model.StoredLog;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;

/** Simple in-memory store (keeps the last 1000 logs). Swap for a DB/Elasticsearch in real life. */
@Component
public class LogStorage {

    private static final int MAX = 1000;

    private final Deque<StoredLog> logs = new ConcurrentLinkedDeque<>();
    private final Map<Integer, AtomicLong> perPartition = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> perThread = new ConcurrentHashMap<>();

    public void save(StoredLog log) {
        logs.addFirst(log);
        while (logs.size() > MAX) logs.pollLast();
        perPartition.computeIfAbsent(log.partition(), p -> new AtomicLong()).incrementAndGet();
        perThread.computeIfAbsent(log.consumerThread(), t -> new AtomicLong()).incrementAndGet();
    }

    public List<StoredLog> find(String service, LogLevel level, int limit) {
        return logs.stream()
                .filter(l -> service == null || l.event().service().equals(service))
                .filter(l -> level == null || l.event().level() == level)
                .limit(limit)
                .toList();
    }

    public Map<String, Object> stats() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("storedLogs", logs.size());
        s.put("consumedPerPartition", new TreeMap<>(perPartition));
        s.put("consumedPerThread", new TreeMap<>(perThread));
        return s;
    }
}
