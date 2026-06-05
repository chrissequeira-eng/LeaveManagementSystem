package com.leavemanagementsystem.employeeservice.dto;

import lombok.Data;

@Data
public class UserRegisteredEvent {

    private Long userId;
    private String email;
    private String firstName;
    private String lastName;
}
