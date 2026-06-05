package com.leavemanagementsystem.employeeservice.dto;

import com.leavemanagementsystem.employeeservice.domain.enums.EmployeeStatus;
import com.leavemanagementsystem.employeeservice.domain.enums.EmploymentType;
import com.leavemanagementsystem.employeeservice.domain.enums.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class EmployeeRequest {

    private Long userId;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String firstName;

    @NotBlank
    private String lastName;

    private UUID departmentId;

    private UUID managerId;

    @NotNull
    private EmploymentType employmentType;

    @NotNull
    private EmployeeStatus status;

    @NotNull
    private RoleType roleType;
}
