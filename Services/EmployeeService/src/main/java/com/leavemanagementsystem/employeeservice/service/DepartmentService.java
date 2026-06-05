package com.leavemanagementsystem.employeeservice.service;

import com.leavemanagementsystem.employeeservice.domain.entity.Department;
import com.leavemanagementsystem.employeeservice.domain.repository.DepartmentRepository;
import com.leavemanagementsystem.employeeservice.dto.DepartmentRequest;
import com.leavemanagementsystem.employeeservice.dto.DepartmentResponse;
import com.leavemanagementsystem.employeeservice.exception.DepartmentNotFoundException;
import com.leavemanagementsystem.employeeservice.mapper.EmployeeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeMapper employeeMapper;

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        if (departmentRepository.existsByName(request.getName())) {
            throw new IllegalArgumentException("Department name already exists: " + request.getName());
        }
        Department department = new Department();
        department.setName(request.getName());
        department.setDescription(request.getDescription());
        Department saved = departmentRepository.save(department);
        log.info("Created department id={}", saved.getId());
        return employeeMapper.toResponse(saved);
    }

    @Transactional
    public DepartmentResponse update(UUID id, DepartmentRequest request) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException(id));
        department.setName(request.getName());
        department.setDescription(request.getDescription());
        return employeeMapper.toResponse(departmentRepository.save(department));
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listAll() {
        return departmentRepository.findAll().stream()
                .map(employeeMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Department getEntity(UUID id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException(id));
    }
}
