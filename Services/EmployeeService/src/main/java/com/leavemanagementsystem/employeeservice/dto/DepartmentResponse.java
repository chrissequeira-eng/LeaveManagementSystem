package com.leavemanagementsystem.employeeservice.dto;

import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
@Builder
public class DepartmentResponse {

    UUID id;
    String name;
    String description;
    Instant createdAt;
    Instant updatedAt;
}
