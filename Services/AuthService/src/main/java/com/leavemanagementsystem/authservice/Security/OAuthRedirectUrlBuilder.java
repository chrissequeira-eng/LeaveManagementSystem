package com.leavemanagementsystem.authservice.Security;

import com.leavemanagementsystem.authservice.Config.OAuth2Properties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class OAuthRedirectUrlBuilder {

    private final OAuth2Properties oauth2Properties;

    public String successUrl(HttpServletRequest request) {
        return build(request, Map.of("login", "success"));
    }

    public String failureUrl(HttpServletRequest request, String errorCode, String message) {
        return build(request, Map.of(
                "error", errorCode,
                "message", message != null ? message : ""
        ));
    }

    private String build(HttpServletRequest request, Map<String, String> queryParams) {
        String configured = oauth2Properties.frontendRedirectUrl();
        UriComponentsBuilder builder;

        if (configured.startsWith("http://") || configured.startsWith("https://")) {
            builder = UriComponentsBuilder.fromUriString(configured);
        } else {
            String path = configured.startsWith("/") ? configured : "/" + configured;
            builder = ServletUriComponentsBuilder.fromContextPath(request).path(path);
        }

        queryParams.forEach(builder::queryParam);
        return builder.build().toUriString();
    }
}
