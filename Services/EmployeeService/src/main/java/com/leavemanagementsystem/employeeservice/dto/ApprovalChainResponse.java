package com.leavemanagementsystem.employeeservice.dto;

import lombok.Builder;
import lombok.Value;

import java.util.List;
import java.util.UUID;

@Value
@Builder
public class ApprovalChainResponse {

    UUID employeeId;
    List<ApproverDto> approvers;
}
