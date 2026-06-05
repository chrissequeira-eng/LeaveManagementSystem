package com.leavemanagementsystem.employeeservice.kafka;

import com.leavemanagementsystem.employeeservice.domain.repository.EmployeeRepository;
import com.leavemanagementsystem.employeeservice.dto.UserRegisteredEvent;
import com.leavemanagementsystem.employeeservice.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserRegisteredEventConsumer {

    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;

    @KafkaListener(
            topics = "${app.kafka.topics.user-registered}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(UserRegisteredEvent event) {
        if (event.getUserId() == null || event.getEmail() == null || event.getEmail().isBlank()) {
            log.warn("Ignoring invalid UserRegisteredEvent: {}", event);
            return;
        }

        if (employeeRepository.existsByUserId(event.getUserId())) {
            log.debug("Employee already exists for userId={}, skipping", event.getUserId());
            return;
        }

        employeeService.createShell(
                event.getUserId(),
                event.getEmail(),
                event.getFirstName(),
                event.getLastName()
        );
        log.info("Created shell employee for userId={}", event.getUserId());
    }
}
