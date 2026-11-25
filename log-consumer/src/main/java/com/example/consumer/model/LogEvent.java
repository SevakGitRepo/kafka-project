package com.example.consumer.model;

import java.time.Instant;

/** Mirror of the producer's LogEvent; JSON on the wire is the contract between the two services. */
public record LogEvent(String id, String service, LogLevel level, String message, Instant timestamp) {
}
