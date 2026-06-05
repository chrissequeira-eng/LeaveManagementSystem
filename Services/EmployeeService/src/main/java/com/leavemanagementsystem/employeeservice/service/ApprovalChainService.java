package com.leavemanagementsystem.employeeservice.service;

import com.leavemanagementsystem.employeeservice.config.CacheProperties;
import com.leavemanagementsystem.employeeservice.domain.entity.Employee;
import com.leavemanagementsystem.employeeservice.domain.entity.EmployeeHierarchy;
import com.leavemanagementsystem.employeeservice.domain.enums.RoleType;
import com.leavemanagementsystem.employeeservice.domain.repository.ApprovalChainCacheRepository;
import com.leavemanagementsystem.employeeservice.domain.repository.EmployeeHierarchyRepository;
import com.leavemanagementsystem.employeeservice.domain.repository.EmployeeRepository;
import com.leavemanagementsystem.employeeservice.dto.ApprovalChainResponse;
import com.leavemanagementsystem.employeeservice.dto.ApproverDto;
import com.leavemanagementsystem.employeeservice.exception.EmployeeNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApprovalChainService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeHierarchyRepository hierarchyRepository;
    private final ApprovalChainCacheRepository approvalChainCacheRepository;
    private final CacheProperties cacheProperties;

    @Transactional(readOnly = true)
    public ApprovalChainResponse getApprovalChain(UUID employeeId) {
        return approvalChainCacheRepository.findByEmployeeId(employeeId)
                .orElseGet(() -> loadAndCache(employeeId));
    }

    public void evictApprovalChain(UUID employeeId) {
        approvalChainCacheRepository.delete(employeeId);
    }

    private ApprovalChainResponse loadAndCache(UUID employeeId) {
        employeeRepository.findById(employeeId).orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        List<EmployeeHierarchy> ancestors = hierarchyRepository.findAncestors(employeeId);
        List<ApproverDto> approvers = new ArrayList<>();

        for (EmployeeHierarchy row : ancestors) {
            employeeRepository.findById(row.getAncestorId()).ifPresent(ancestor -> {
                if (ancestor.isActive()) {
                    approvers.add(toApproverDto(ancestor, row.getDepth()));
                }
            });
        }

        approvers.sort(Comparator
                .comparingInt(ApproverDto::getDepth)
                .thenComparing(approver -> rolePriority(approver.getRoleType())));

        ApprovalChainResponse response = ApprovalChainResponse.builder()
                .employeeId(employeeId)
                .approvers(List.copyOf(approvers))
                .build();

        approvalChainCacheRepository.save(
                employeeId,
                response,
                Duration.ofSeconds(cacheProperties.approvalChainTtlSeconds())
        );
        log.debug("Cached approval chain for employee {} ({} approvers)", employeeId, approvers.size());
        return response;
    }

    private static ApproverDto toApproverDto(Employee employee, int depth) {
        return ApproverDto.builder()
                .employeeId(employee.getId())
                .userId(employee.getUserId())
                .email(employee.getEmail())
                .firstName(employee.getFirstName())
                .lastName(employee.getLastName())
                .roleType(employee.getRoleType())
                .depth(depth)
                .build();
    }

    private static int rolePriority(RoleType roleType) {
        return switch (roleType) {
            case ADMIN -> 0;
            case HR -> 1;
            case TEAM_LEAD -> 2;
            case EMPLOYEE -> 3;
        };
    }
}
