package com.example.consumer.alerts;

import com.example.consumer.model.Alert;
import com.example.consumer.model.LogEvent;
import com.example.consumer.model.LogLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Alert rules:
 *  - any FATAL log -> immediate alert
 *  - N ERROR logs from the same service inside a time window -> "error burst" alert
 *
 * The window is measured on the event's own timestamp, not on the time we read it.
 * Otherwise, replaying a backlog (consumer was down, lag built up) would squeeze
 * hours of errors into a few milliseconds and raise false "burst" alerts.
 */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);
    private static final int MAX_ALERTS = 200;

    private final int errorThreshold;
    private final Duration window;
    private final Map<String, Deque<Instant>> recentErrors = new ConcurrentHashMap<>();
    private final Deque<Alert> alerts = new ConcurrentLinkedDeque<>();
    private final AtomicInteger alertCount = new AtomicInteger();

    public AlertService(@Value("${app.alerts.error-threshold}") int errorThreshold,
                        @Value("${app.alerts.window}") Duration window) {
        if (errorThreshold < 1) throw new IllegalArgumentException("app.alerts.error-threshold must be >= 1");
        if (window.isNegative() || window.isZero()) throw new IllegalArgumentException("app.alerts.window must be > 0");
        this.errorThreshold = errorThreshold;
        this.window = window;
    }

    public void evaluate(LogEvent event) {
        if (event.level() == LogLevel.FATAL) {
            raise(new Alert(event.service(), "FATAL log received", event, Instant.now()));
        } else if (event.level() == LogLevel.ERROR) {
            Instant at = event.timestamp() != null ? event.timestamp() : Instant.now();
            Deque<Instant> times = recentErrors.computeIfAbsent(event.service(), s -> new ArrayDeque<>());
            synchronized (times) {
                times.addLast(at);
                Instant cutoff = at.minus(window);
                while (!times.isEmpty() && times.peekFirst().isBefore(cutoff)) times.pollFirst();
                if (times.size() >= errorThreshold) {
                    raise(new Alert(event.service(),
                            times.size() + " ERRORs within " + window.toSeconds() + "s", event, Instant.now()));
                    times.clear(); // reset so we don't alert on every following error
                }
            }
        }
    }

    private void raise(Alert alert) {
        log.warn("🚨 ALERT [{}] {} -> '{}'", alert.service(), alert.reason(), alert.trigger().message());
        alerts.addFirst(alert);
        if (alertCount.incrementAndGet() > MAX_ALERTS && alerts.pollLast() != null) {
            alertCount.decrementAndGet();
        }
    }

    /** Newest first. */
    public List<Alert> all() {
        return List.copyOf(alerts);
    }
}
