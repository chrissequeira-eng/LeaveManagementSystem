package com.leavemanagementsystem.apigateway.Config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth")
public record GatewayAuthProperties(
        Jwt jwt,
        Cookie cookie
) {
    public record Jwt(String secret) {
    }

    public record Cookie(String accessName, String sessionName) {
    }
}
