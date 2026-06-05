package com.leavemanagementsystem.employeeservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class ManagerAssignmentRequest {

    @NotNull
    private UUID managerId;
}
