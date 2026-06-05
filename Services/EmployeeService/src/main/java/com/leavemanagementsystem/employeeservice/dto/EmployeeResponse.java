package com.leavemanagementsystem.employeeservice.dto;

import com.leavemanagementsystem.employeeservice.domain.enums.EmployeeStatus;
import com.leavemanagementsystem.employeeservice.domain.enums.EmploymentType;
import com.leavemanagementsystem.employeeservice.domain.enums.RoleType;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
@Builder
public class EmployeeResponse {

    UUID id;
    Long userId;
    String email;
    String firstName;
    String lastName;
    UUID departmentId;
    String departmentName;
    UUID managerId;
    EmploymentType employmentType;
    EmployeeStatus status;
    RoleType roleType;
    boolean active;
    Instant createdAt;
    Instant updatedAt;
}
