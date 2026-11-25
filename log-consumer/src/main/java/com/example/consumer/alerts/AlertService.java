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

/**
 * Alert rules:
 *  - any FATAL log -> immediate alert
 *  - N ERROR logs from the same service inside a time window -> "error burst" alert
 */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final int errorThreshold;
    private final Duration window;
    private final Map<String, Deque<Instant>> recentErrors = new ConcurrentHashMap<>();
    private final Deque<Alert> alerts = new ConcurrentLinkedDeque<>();

    public AlertService(@Value("${app.alerts.error-threshold}") int errorThreshold,
                        @Value("${app.alerts.window}") Duration window) {
        this.errorThreshold = errorThreshold;
        this.window = window;
    }

    public void evaluate(LogEvent event) {
        if (event.level() == LogLevel.FATAL) {
            raise(new Alert(event.service(), "FATAL log received", event, Instant.now()));
        } else if (event.level() == LogLevel.ERROR) {
            Deque<Instant> times = recentErrors.computeIfAbsent(event.service(), s -> new ArrayDeque<>());
            synchronized (times) {
                Instant now = Instant.now();
                times.addLast(now);
                while (!times.isEmpty() && times.peekFirst().isBefore(now.minus(window))) times.pollFirst();
                if (times.size() >= errorThreshold) {
                    raise(new Alert(event.service(),
                            times.size() + " ERRORs within " + window.toSeconds() + "s", event, now));
                    times.clear(); // reset so we don't alert on every following error
                }
            }
        }
    }

    private void raise(Alert alert) {
        log.warn("🚨 ALERT [{}] {} -> '{}'", alert.service(), alert.reason(), alert.trigger().message());
        alerts.addFirst(alert);
        while (alerts.size() > 200) alerts.pollLast();
    }

    public List<Alert> all() {
        return List.copyOf(alerts);
    }
}
