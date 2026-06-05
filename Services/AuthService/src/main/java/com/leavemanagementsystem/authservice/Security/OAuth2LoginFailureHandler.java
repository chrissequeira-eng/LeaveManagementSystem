package com.leavemanagementsystem.authservice.Security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class OAuth2LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private final OAuthRedirectUrlBuilder redirectUrlBuilder;
    private final AuthCookieService authCookieService;

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        authCookieService.clearAuthCookies(response);
        getRedirectStrategy().sendRedirect(
                request,
                response,
                redirectUrlBuilder.failureUrl(request, "google_login_failed", exception.getMessage())
        );
    }
}
