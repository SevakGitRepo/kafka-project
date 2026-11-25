package com.example.producer.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    /** Spring's KafkaAdmin creates this topic on startup if it doesn't exist. */
    @Bean
    public NewTopic logsTopic(@Value("${app.kafka.topic}") String topic) {
        return TopicBuilder.name(topic)
                .partitions(3)   // 3 partitions -> up to 3 consumers in one group can work in parallel
                .replicas(1)     // single broker locally
                .build();
    }
}
