package com.leavemanagementsystem.employeeservice.service;

import com.leavemanagementsystem.employeeservice.domain.entity.Department;
import com.leavemanagementsystem.employeeservice.domain.entity.Employee;
import com.leavemanagementsystem.employeeservice.domain.enums.EmployeeStatus;
import com.leavemanagementsystem.employeeservice.domain.repository.EmployeeRepository;
import com.leavemanagementsystem.employeeservice.dto.EmployeeCreatedEvent;
import com.leavemanagementsystem.employeeservice.dto.EmployeeRequest;
import com.leavemanagementsystem.employeeservice.dto.EmployeeResponse;
import com.leavemanagementsystem.employeeservice.exception.EmployeeNotFoundException;
import com.leavemanagementsystem.employeeservice.kafka.EmployeeCreatedEventProducer;
import com.leavemanagementsystem.employeeservice.mapper.EmployeeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentService departmentService;
    private final HierarchyService hierarchyService;
    private final EmployeeMapper employeeMapper;
    private final EmployeeCreatedEventProducer employeeCreatedEventProducer;

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        Employee employee = employeeMapper.toEntity(request);
        applyDepartment(request.getDepartmentId(), employee);
        if (request.getManagerId() != null) {
            employee.setManagerId(request.getManagerId());
        }
        Employee saved = employeeRepository.save(employee);
        hierarchyService.initializeSelfReference(saved.getId());
        if (request.getManagerId() != null) {
            hierarchyService.assignManager(saved.getId(), request.getManagerId());
        }
        employeeCreatedEventProducer.publish(EmployeeCreatedEvent.builder()
                .employeeId(saved.getId())
                .userId(saved.getUserId())
                .email(saved.getEmail())
                .occurredAt(Instant.now())
                .build());
        log.info("Created employee id={}", saved.getId());
        return employeeMapper.toResponse(saved);
    }

    @Transactional
    public EmployeeResponse createShell(Long userId, String email, String firstName, String lastName) {
        Employee employee = new Employee();
        employee.setUserId(userId);
        employee.setEmail(email);
        employee.setFirstName(firstName != null && !firstName.isBlank() ? firstName : "New");
        employee.setLastName(lastName != null && !lastName.isBlank() ? lastName : "User");
        employee.setActive(true);
        Employee saved = employeeRepository.save(employee);
        hierarchyService.initializeSelfReference(saved.getId());
        employeeCreatedEventProducer.publish(EmployeeCreatedEvent.builder()
                .employeeId(saved.getId())
                .userId(saved.getUserId())
                .email(saved.getEmail())
                .occurredAt(Instant.now())
                .build());
        log.info("Created shell employee id={} for userId={}", saved.getId(), userId);
        return employeeMapper.toResponse(saved);
    }

    @Transactional
    public EmployeeResponse update(UUID id, EmployeeRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(id));
        employeeMapper.updateEntity(request, employee);
        applyDepartment(request.getDepartmentId(), employee);
        if (request.getManagerId() != null && !request.getManagerId().equals(employee.getManagerId())) {
            hierarchyService.assignManager(id, request.getManagerId());
        }
        return employeeMapper.toResponse(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getById(UUID id) {
        return employeeMapper.toResponse(findEmployee(id));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getByUserId(Long userId) {
        return employeeRepository.findByUserId(userId)
                .map(employeeMapper::toResponse)
                .orElseThrow(() -> new EmployeeNotFoundException(userId));
    }

    @Transactional(readOnly = true)
    public Page<EmployeeResponse> listActive(Pageable pageable) {
        return employeeRepository.findByActiveTrue(pageable).map(employeeMapper::toResponse);
    }

    @Transactional
    public void deactivate(UUID id) {
        Employee employee = findEmployee(id);
        employee.setActive(false);
        employee.setStatus(EmployeeStatus.INACTIVE);
        employeeRepository.save(employee);
        log.info("Deactivated employee id={}", id);
    }

    private Employee findEmployee(UUID id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    private void applyDepartment(UUID departmentId, Employee employee) {
        if (departmentId == null) {
            employee.setDepartment(null);
            return;
        }
        Department department = departmentService.getEntity(departmentId);
        employee.setDepartment(department);
    }
}
