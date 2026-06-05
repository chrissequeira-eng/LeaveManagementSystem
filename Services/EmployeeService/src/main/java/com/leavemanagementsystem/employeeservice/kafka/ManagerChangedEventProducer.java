package com.leavemanagementsystem.employeeservice.kafka;

import com.leavemanagementsystem.employeeservice.config.KafkaTopicProperties;
import com.leavemanagementsystem.employeeservice.dto.ManagerChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ManagerChangedEventProducer {

    private final KafkaTemplate<String, ManagerChangedEvent> kafkaTemplate;
    private final KafkaTopicProperties kafkaTopicProperties;

    public void publish(ManagerChangedEvent event) {
        kafkaTemplate.send(kafkaTopicProperties.managerChanged(), event.getEmployeeId().toString(), event);
        log.info("Published ManagerChangedEvent employeeId={}", event.getEmployeeId());
    }
}
