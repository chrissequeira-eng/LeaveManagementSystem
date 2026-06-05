package com.leavemanagementsystem.employeeservice.exception;

import java.util.UUID;

public class HierarchyCycleException extends RuntimeException {

    public HierarchyCycleException(UUID employeeId, UUID managerId) {
        super("Cannot assign manager " + managerId + " to employee " + employeeId + ": hierarchy cycle detected");
    }
}
