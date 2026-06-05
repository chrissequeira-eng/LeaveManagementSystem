package com.leavemanagementsystem.employeeservice.security;

import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

@Getter
public class GatewayHeaderAuthToken extends AbstractAuthenticationToken {

    private final Long userId;
    private final String email;
    private final String role;

    public GatewayHeaderAuthToken(Long userId, String email, String role) {
        super(List.of(new SimpleGrantedAuthority(role)));
        this.userId = userId;
        this.email = email;
        this.role = role;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public Object getPrincipal() {
        return email;
    }
}
