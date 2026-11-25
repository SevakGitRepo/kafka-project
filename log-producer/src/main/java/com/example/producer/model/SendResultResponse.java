package com.example.producer.model;

/** Tells the caller where Kafka physically stored the record. */
public record SendResultResponse(String id, String topic, String key, int partition, long offset) {
}
