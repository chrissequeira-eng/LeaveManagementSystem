package com.leavemanagementsystem.employeeservice.kafka;

import com.leavemanagementsystem.employeeservice.config.KafkaTopicProperties;
import com.leavemanagementsystem.employeeservice.dto.EmployeeCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmployeeCreatedEventProducer {

    private final KafkaTemplate<String, EmployeeCreatedEvent> kafkaTemplate;
    private final KafkaTopicProperties kafkaTopicProperties;

    public void publish(EmployeeCreatedEvent event) {
        kafkaTemplate.send(kafkaTopicProperties.employeeCreated(), event.getEmployeeId().toString(), event);
        log.info("Published EmployeeCreatedEvent employeeId={}", event.getEmployeeId());
    }
}
