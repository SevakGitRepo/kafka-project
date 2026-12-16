package com.example.producer.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** service is the Kafka key (decides the partition), so keep it short; message is capped well below Kafka's 1 MB limit. */
public record CreateLogRequest(@NotBlank @Size(max = 100) String service,
                               @NotNull LogLevel level,
                               @NotBlank @Size(max = 10_000) String message) {
}
