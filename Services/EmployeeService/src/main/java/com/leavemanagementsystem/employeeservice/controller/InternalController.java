package com.leavemanagementsystem.employeeservice.controller;

import com.leavemanagementsystem.employeeservice.dto.ApprovalChainResponse;
import com.leavemanagementsystem.employeeservice.service.ApprovalChainService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Hidden
@RestController
@RequestMapping("/api/employees/internal")
@RequiredArgsConstructor
public class InternalController {

    private final ApprovalChainService approvalChainService;

    @GetMapping("/{employeeId}/approval-chain")
    public ResponseEntity<ApprovalChainResponse> getApprovalChain(@PathVariable UUID employeeId) {
        return ResponseEntity.ok(approvalChainService.getApprovalChain(employeeId));
    }
}
