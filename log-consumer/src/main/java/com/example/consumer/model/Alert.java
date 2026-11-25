package com.example.consumer.model;

import java.time.Instant;

public record Alert(String service, String reason, LogEvent trigger, Instant createdAt) {
}
