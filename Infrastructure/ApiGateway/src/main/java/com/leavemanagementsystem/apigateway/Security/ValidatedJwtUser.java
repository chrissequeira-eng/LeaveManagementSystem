package com.leavemanagementsystem.apigateway.Security;

public record ValidatedJwtUser(
        long userId,
        String email,
        String roles
) {
}
