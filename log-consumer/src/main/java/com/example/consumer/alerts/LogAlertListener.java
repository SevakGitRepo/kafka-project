package com.example.consumer.alerts;

import com.example.consumer.model.LogEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumer group "log-alerts": a SEPARATE group, so it also receives every log,
 * independently of "log-storage" (each group tracks its own offsets).
 * One consumer here -> it owns all 3 partitions.
 */
@Component
public class LogAlertListener {

    private final AlertService alertService;

    public LogAlertListener(AlertService alertService) {
        this.alertService = alertService;
    }

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "log-alerts", concurrency = "1")
    public void onLog(LogEvent event) {
        alertService.evaluate(event);
    }
}
