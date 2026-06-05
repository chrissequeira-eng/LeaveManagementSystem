package com.leavemanagementsystem.employeeservice.dto;

import com.leavemanagementsystem.employeeservice.domain.enums.RoleType;
import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class ApproverDto {

    UUID employeeId;
    Long userId;
    String email;
    String firstName;
    String lastName;
    RoleType roleType;
    int depth;
}
