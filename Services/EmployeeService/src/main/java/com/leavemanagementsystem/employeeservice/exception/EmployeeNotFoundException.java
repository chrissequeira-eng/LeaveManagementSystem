package com.leavemanagementsystem.employeeservice.exception;

import java.util.UUID;

public class EmployeeNotFoundException extends RuntimeException {

    public EmployeeNotFoundException(UUID id) {
        super("Employee not found: " + id);
    }

    public EmployeeNotFoundException(Long userId) {
        super("Employee not found for userId: " + userId);
    }
}
