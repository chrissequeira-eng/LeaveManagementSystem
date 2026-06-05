package com.leavemanagementsystem.employeeservice.service;

import com.leavemanagementsystem.employeeservice.domain.entity.Employee;
import com.leavemanagementsystem.employeeservice.domain.entity.EmployeeHierarchy;
import com.leavemanagementsystem.employeeservice.domain.repository.EmployeeHierarchyRepository;
import com.leavemanagementsystem.employeeservice.domain.repository.EmployeeRepository;
import com.leavemanagementsystem.employeeservice.exception.EmployeeNotFoundException;
import com.leavemanagementsystem.employeeservice.exception.HierarchyCycleException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class HierarchyService {

    private final EmployeeHierarchyRepository hierarchyRepository;
    private final EmployeeRepository employeeRepository;

    @Transactional
    public void initializeSelfReference(UUID employeeId) {
        EmployeeHierarchy self = new EmployeeHierarchy(employeeId, employeeId, 0);
        hierarchyRepository.save(self);
        log.debug("Initialized hierarchy self-reference for employee {}", employeeId);
    }

    @Transactional
    public void assignManager(UUID employeeId, UUID managerId) {
        if (employeeId.equals(managerId)) {
            throw new HierarchyCycleException(employeeId, managerId);
        }

        employeeRepository.findById(managerId).orElseThrow(() -> new EmployeeNotFoundException(managerId));
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        if (hierarchyRepository.existsPathFromDescendantToAncestor(employeeId, managerId)) {
            throw new HierarchyCycleException(employeeId, managerId);
        }

        hierarchyRepository.deleteNonSelfByDescendantId(employeeId);

        List<EmployeeHierarchy> managerPaths = hierarchyRepository.findAllByIdDescendantId(managerId);
        List<EmployeeHierarchy> newRows = new ArrayList<>();
        for (EmployeeHierarchy path : managerPaths) {
            int newDepth = path.getDepth() + 1;
            newRows.add(new EmployeeHierarchy(path.getAncestorId(), employeeId, newDepth));
        }

        hierarchyRepository.saveAll(newRows);

        employee.setManagerId(managerId);
        employeeRepository.save(employee);
        log.info("Assigned manager {} to employee {}", managerId, employeeId);
    }

    @Transactional(readOnly = true)
    public List<UUID> getReportingChain(UUID employeeId) {
        return hierarchyRepository.findAncestors(employeeId).stream()
                .map(EmployeeHierarchy::getAncestorId)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Employee> getDirectReports(UUID managerId) {
        return hierarchyRepository.findDirectDescendants(managerId).stream()
                .map(row -> employeeRepository.findById(row.getDescendantId()))
                .flatMap(java.util.Optional::stream)
                .filter(Employee::isActive)
                .toList();
    }
}
