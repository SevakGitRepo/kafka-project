package com.example.producer.model;

import java.time.Instant;

/** The message that is serialized to JSON and written to the "logs" topic. */
public record LogEvent(String id, String service, LogLevel level, String message, Instant timestamp) {
}
