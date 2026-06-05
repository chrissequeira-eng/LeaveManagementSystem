package com.leavemanagementsystem.employeeservice.dto;

import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
@Builder
public class EmployeeCreatedEvent {

    UUID employeeId;
    Long userId;
    String email;
    Instant occurredAt;
}
