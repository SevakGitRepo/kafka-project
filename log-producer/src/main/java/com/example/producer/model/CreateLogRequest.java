package com.example.producer.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateLogRequest(@NotBlank String service, @NotNull LogLevel level, @NotBlank String message) {
}
