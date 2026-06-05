package com.leavemanagementsystem.employeeservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.kafka")
public record KafkaTopicProperties(
        String userRegistered,
        String employeeCreated,
        String managerChanged
) {
}
