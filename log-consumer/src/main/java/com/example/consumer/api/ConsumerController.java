package com.example.consumer.api;

import com.example.consumer.alerts.AlertService;
import com.example.consumer.model.Alert;
import com.example.consumer.model.LogLevel;
import com.example.consumer.model.StoredLog;
import com.example.consumer.storage.LogStorage;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ConsumerController {

    private final LogStorage storage;
    private final AlertService alerts;

    public ConsumerController(LogStorage storage, AlertService alerts) {
        this.storage = storage;
        this.alerts = alerts;
    }

    @GetMapping("/logs")
    public List<StoredLog> logs(@RequestParam(required = false) String service,
                                @RequestParam(required = false) LogLevel level,
                                @RequestParam(defaultValue = "50") @Min(1) @Max(1000) int limit) {
        return storage.find(service, level, limit);
    }

    @GetMapping("/alerts")
    public List<Alert> alerts() {
        return alerts.all();
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return storage.stats();
    }
}
