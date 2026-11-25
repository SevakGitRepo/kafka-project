package com.example.producer.api;

import com.example.producer.model.LogEvent;
import com.example.producer.model.SendResultResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class LogProducerService {

    private static final Logger log = LoggerFactory.getLogger(LogProducerService.class);

    private final KafkaTemplate<String, LogEvent> kafkaTemplate;
    private final String topic;

    public LogProducerService(KafkaTemplate<String, LogEvent> kafkaTemplate,
                              @Value("${app.kafka.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /**
     * The key is the service name: Kafka hashes the key to pick a partition,
     * so all logs of one service land in the same partition and stay ordered.
     */
    public CompletableFuture<SendResultResponse> send(LogEvent event) {
        return kafkaTemplate.send(topic, event.service(), event)
                .thenApply(this::toResponse)
                .whenComplete((r, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send log {}", event.id(), ex);
                    } else {
                        log.info("Sent {} [{}] -> partition={} offset={}",
                                event.service(), event.level(), r.partition(), r.offset());
                    }
                });
    }

    private SendResultResponse toResponse(SendResult<String, LogEvent> result) {
        var md = result.getRecordMetadata();
        var rec = result.getProducerRecord();
        return new SendResultResponse(rec.value().id(), md.topic(), rec.key(), md.partition(), md.offset());
    }
}
