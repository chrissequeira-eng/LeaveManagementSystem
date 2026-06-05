package com.leavemanagementsystem.authservice.Controller;

import com.leavemanagementsystem.authservice.Entity.User;
import com.leavemanagementsystem.authservice.Repository.UserRepository;
import com.leavemanagementsystem.authservice.Security.AuthCookieService;
import com.leavemanagementsystem.authservice.Security.JwtService;
import com.leavemanagementsystem.authservice.Security.EstablishSessionService;
import com.leavemanagementsystem.authservice.Security.RefreshTokenService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthCookieService authCookieService;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final EstablishSessionService establishSessionService;

    @GetMapping("/google")
    public void googleLogin(HttpServletResponse response) throws IOException {
        response.sendRedirect("/oauth2/authorization/google");
    }

    @GetMapping("/establish-session")
    public void establishSession(
            @RequestParam(name = "ticket", required = false) String ticket,
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {
        var tokens = establishSessionService.resolvePendingTokens(ticket, request);
        if (tokens.isEmpty()) {
            response.sendRedirect("/callback.html?error=establish_failed&message=invalid_or_expired_ticket");
            return;
        }

        authCookieService.setAuthCookies(response, tokens.get().accessToken(), tokens.get().refreshToken());

        // 200 + Set-Cookie survives some gateways better than 302 with multiple Set-Cookie headers.
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("text/html;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta http-equiv="refresh" content="0;url=/callback.html?login=success">
                  <title>Signing in</title>
                </head>
                <body>
                  <p>Signing you in… <a href="/callback.html?login=success">Continue</a></p>
                </body>
                </html>
                """);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status(HttpServletRequest request) {
        boolean cookieHeaderPresent = request.getHeader("Cookie") != null
                && !request.getHeader("Cookie").isBlank();
        var cookieNames = authCookieService.listPresentCookieNames(request);
        boolean hasRefreshCookie = authCookieService.getRefreshCookieValue(request).isPresent();

        return authCookieService.getAccessCookieValue(request)
                .map(token -> {
                    try {
                        String email = jwtService.extractUsername(token);
                        if (jwtService.isTokenValid(token, email)) {
                            return ResponseEntity.<Map<String, Object>>ok(Map.of(
                                    "authenticated", true,
                                    "email", email,
                                    "cookieHeaderPresent", cookieHeaderPresent,
                                    "cookieNames", cookieNames
                            ));
                        }
                    } catch (Exception ignored) {
                        // invalid or expired token
                    }
                    return ResponseEntity.<Map<String, Object>>ok(Map.of(
                            "authenticated", false,
                            "reason", "invalid_or_expired_access_token",
                            "cookieHeaderPresent", cookieHeaderPresent,
                            "cookieNames", cookieNames,
                            "hasRefreshCookie", hasRefreshCookie
                    ));
                })
                .orElseGet(() -> ResponseEntity.ok(Map.of(
                        "authenticated", false,
                        "reason", hasRefreshCookie
                                ? "missing_access_token_try_refresh"
                                : "missing_access_token_cookie",
                        "cookieHeaderPresent", cookieHeaderPresent,
                        "cookieNames", cookieNames,
                        "hasRefreshCookie", hasRefreshCookie
                )));
    }

    @PostMapping("/refresh")
    public ResponseEntity<Map<String, String>> refresh(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = authCookieService.getRefreshCookieValue(request).orElse(null);
        if (refreshToken == null || refreshToken.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "missing_refresh_token"));
        }

        String email = refreshTokenService.consumeAndValidate(refreshToken);
        if (email == null || email.isBlank()) {
            authCookieService.clearAuthCookies(response);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "invalid_refresh_token"));
        }

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            refreshTokenService.revoke(refreshToken);
            authCookieService.clearAuthCookies(response);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "user_not_found"));
        }

        String newAccessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRoles());
        String newRefreshToken = refreshTokenService.rotate(refreshToken, user.getEmail());

        authCookieService.setAuthCookies(response, newAccessToken, newRefreshToken);

        return ResponseEntity.ok(Map.of("status", "refreshed"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request, HttpServletResponse response) {
        authCookieService.getRefreshCookieValue(request).ifPresent(refreshTokenService::revoke);
        authCookieService.clearAuthCookies(response);

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.ok(Map.of("status", "logged_out"));
    }

    @GetMapping("/hello")
    public String hello() {
        return "Authenticated Successfully";
    }
}
