package com.leavemanagementsystem.employeeservice.service;

import com.leavemanagementsystem.employeeservice.domain.entity.Employee;
import com.leavemanagementsystem.employeeservice.domain.repository.EmployeeRepository;
import com.leavemanagementsystem.employeeservice.dto.ManagerChangedEvent;
import com.leavemanagementsystem.employeeservice.exception.EmployeeNotFoundException;
import com.leavemanagementsystem.employeeservice.kafka.ManagerChangedEventProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ManagerAssignmentService {

    private final EmployeeRepository employeeRepository;
    private final HierarchyService hierarchyService;
    private final ApprovalChainService approvalChainService;
    private final ManagerChangedEventProducer managerChangedEventProducer;

    @Transactional
    public void assignManager(UUID employeeId, UUID managerId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));
        UUID previousManagerId = employee.getManagerId();

        hierarchyService.assignManager(employeeId, managerId);
        approvalChainService.evictApprovalChain(employeeId);

        managerChangedEventProducer.publish(ManagerChangedEvent.builder()
                .employeeId(employeeId)
                .userId(employee.getUserId())
                .email(employee.getEmail())
                .previousManagerId(previousManagerId)
                .newManagerId(managerId)
                .occurredAt(Instant.now())
                .build());

        log.info("Manager assignment completed for employee {}", employeeId);
    }
}
