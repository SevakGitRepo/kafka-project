package com.example.consumer.model;

import java.time.Instant;

/** A log plus the Kafka coordinates it was read from. */
public record StoredLog(LogEvent event, int partition, long offset, String consumerThread, Instant receivedAt) {
}
