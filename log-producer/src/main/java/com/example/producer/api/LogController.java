package com.example.producer.api;

import com.example.producer.model.CreateLogRequest;
import com.example.producer.model.LogEvent;
import com.example.producer.model.LogLevel;
import com.example.producer.model.SendResultResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

@RestController
@RequestMapping("/api/logs")
public class LogController {

    private static final List<String> SERVICES = List.of("auth-service", "order-service", "payment-service", "inventory-service");
    private static final LogLevel[] LEVELS = LogLevel.values();
    private static final int MAX_GENERATE = 10_000;

    private final LogProducerService producer;

    public LogController(LogProducerService producer) {
        this.producer = producer;
    }

    /** Publish a single log event. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CompletableFuture<SendResultResponse> create(@Valid @RequestBody CreateLogRequest req) {
        return producer.send(new LogEvent(UUID.randomUUID().toString(), req.service(), req.level(), req.message(), Instant.now()));
    }

    /** Publish N random log events to watch the consumers work. */
    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CompletableFuture<List<SendResultResponse>> generate(
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_GENERATE) int count) {
        var rnd = ThreadLocalRandom.current();
        List<CompletableFuture<SendResultResponse>> futures = IntStream.range(0, count)
                .mapToObj(i -> {
                    String service = SERVICES.get(rnd.nextInt(SERVICES.size()));
                    LogLevel level = LEVELS[rnd.nextInt(LEVELS.length)];
                    return producer.send(new LogEvent(UUID.randomUUID().toString(), service, level,
                            "Random " + level + " message #" + i + " from " + service, Instant.now()));
                })
                .toList();
        // Wait for all sends without blocking the request thread
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                .thenApply(v -> futures.stream().map(CompletableFuture::join).toList());
    }
}
