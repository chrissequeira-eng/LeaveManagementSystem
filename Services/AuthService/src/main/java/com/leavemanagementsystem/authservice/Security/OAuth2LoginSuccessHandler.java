package com.leavemanagementsystem.authservice.Security;

import com.leavemanagementsystem.authservice.Entity.User;
import com.leavemanagementsystem.authservice.Repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final LoginTicketService loginTicketService;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            org.springframework.security.core.Authentication authentication
    ) throws IOException {
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String email = oauth2User.getAttribute("email");

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found after Google login"));

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRoles());
        String refreshToken = refreshTokenService.issueToken(user.getEmail());

        HttpSession session = request.getSession();
        session.setAttribute(AuthSessionAttributes.PENDING_ACCESS_TOKEN, accessToken);
        session.setAttribute(AuthSessionAttributes.PENDING_REFRESH_TOKEN, refreshToken);

        String ticket = loginTicketService.createTicket(accessToken, refreshToken);

        // Set cookies on a separate request so API Gateway does not drop Set-Cookie on the OAuth redirect.
        getRedirectStrategy().sendRedirect(request, response, "/api/auth/establish-session?ticket=" + ticket);
    }
}
