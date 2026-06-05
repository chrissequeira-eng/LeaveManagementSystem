package com.leavemanagementsystem.employeeservice.controller;

import com.leavemanagementsystem.employeeservice.dto.EmployeeRequest;
import com.leavemanagementsystem.employeeservice.dto.EmployeeResponse;
import com.leavemanagementsystem.employeeservice.dto.ManagerAssignmentRequest;
import com.leavemanagementsystem.employeeservice.service.EmployeeService;
import com.leavemanagementsystem.employeeservice.service.ManagerAssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;
    private final ManagerAssignmentService managerAssignmentService;

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody EmployeeRequest request
    ) {
        return ResponseEntity.ok(employeeService.update(id, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(employeeService.getById(id));
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<EmployeeResponse> getByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(employeeService.getByUserId(userId));
    }

    @GetMapping
    public ResponseEntity<Page<EmployeeResponse>> list(Pageable pageable) {
        return ResponseEntity.ok(employeeService.listActive(pageable));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        employeeService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/manager")
    public ResponseEntity<Void> assignManager(
            @PathVariable UUID id,
            @Valid @RequestBody ManagerAssignmentRequest request
    ) {
        managerAssignmentService.assignManager(id, request.getManagerId());
        return ResponseEntity.noContent().build();
    }
}
