package com.example.consumer.storage;

import com.example.consumer.model.LogEvent;
import com.example.consumer.model.StoredLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consumer group "log-storage": receives EVERY log.
 * concurrency = 3 -> 3 consumers in this group, Kafka gives each one partition.
 */
@Component
public class LogStorageListener {

    private static final Logger log = LoggerFactory.getLogger(LogStorageListener.class);

    private final LogStorage storage;

    public LogStorageListener(LogStorage storage) {
        this.storage = storage;
    }

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "log-storage", concurrency = "3")
    public void onLog(@Payload LogEvent event,
                      @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                      @Header(KafkaHeaders.OFFSET) long offset) {
        String thread = Thread.currentThread().getName();
        log.info("[storage] p={} off={} {} {} '{}' ({})", partition, offset, event.service(), event.level(), event.message(), thread);
        storage.save(new StoredLog(event, partition, offset, thread, Instant.now()));
    }
}
