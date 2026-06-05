package com.leavemanagementsystem.authservice.Config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth.cookie")
public record AuthCookieProperties(
        String accessName,
        String refreshName,
        String sessionName,
        boolean useCombinedSessionCookie,
        String sameSite,
        String domain,
        boolean secure,
        int accessMaxAgeSeconds,
        int refreshMaxAgeSeconds
) {
}
