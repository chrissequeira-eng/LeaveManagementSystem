package com.leavemanagementsystem.authservice.Security;

import com.leavemanagementsystem.authservice.Config.AuthCookieProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthCookieService {

    private final AuthCookieProperties authCookieProperties;

    public void setAuthCookies(HttpServletResponse response, String accessToken, String refreshToken) {
        if (authCookieProperties.useCombinedSessionCookie()) {
            String encoded = AuthSessionCookieCodec.encode(accessToken, refreshToken);
            addCookie(
                    response,
                    authCookieProperties.sessionName(),
                    encoded,
                    authCookieProperties.refreshMaxAgeSeconds()
            );
            return;
        }

        addAccessCookie(response, accessToken);
        addRefreshCookie(response, refreshToken);
    }

    public void addAccessCookie(HttpServletResponse response, String token) {
        addCookie(
                response,
                authCookieProperties.accessName(),
                token,
                authCookieProperties.accessMaxAgeSeconds()
        );
    }

    public void addRefreshCookie(HttpServletResponse response, String token) {
        addCookie(
                response,
                authCookieProperties.refreshName(),
                token,
                authCookieProperties.refreshMaxAgeSeconds()
        );
    }

    public Optional<String> getAccessCookieValue(HttpServletRequest request) {
        Optional<String> direct = getCookieValue(request, authCookieProperties.accessName());
        if (direct.isPresent()) {
            return direct;
        }

        return readSessionTokens(request).map(AuthSessionCookieCodec.SessionTokens::accessToken);
    }

    public Optional<String> getRefreshCookieValue(HttpServletRequest request) {
        Optional<String> direct = getCookieValue(request, authCookieProperties.refreshName());
        if (direct.isPresent()) {
            return direct;
        }

        return readSessionTokens(request).map(AuthSessionCookieCodec.SessionTokens::refreshToken);
    }

    public List<String> listPresentCookieNames(HttpServletRequest request) {
        Set<String> names = new LinkedHashSet<>();
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            Arrays.stream(cookies).map(Cookie::getName).forEach(names::add);
        }
        addNamesFromHeader(names, request.getHeader(HttpHeaders.COOKIE));
        addNamesFromHeader(names, request.getHeader("X-Auth-Cookie"));
        return List.copyOf(names);
    }

    public void clearAuthCookies(HttpServletResponse response) {
        clearCookie(response, authCookieProperties.accessName());
        clearCookie(response, authCookieProperties.refreshName());
        clearCookie(response, authCookieProperties.sessionName());
    }

    private Optional<AuthSessionCookieCodec.SessionTokens> readSessionTokens(HttpServletRequest request) {
        return getCookieValue(request, authCookieProperties.sessionName())
                .flatMap(value -> {
                    try {
                        return Optional.of(AuthSessionCookieCodec.decode(value));
                    } catch (IllegalArgumentException ignored) {
                        return Optional.empty();
                    }
                });
    }

    private static void addNamesFromHeader(Set<String> names, String cookieHeader) {
        if (cookieHeader == null || cookieHeader.isBlank()) {
            return;
        }
        for (String part : cookieHeader.split(";")) {
            String trimmed = part.trim();
            int equalsIndex = trimmed.indexOf('=');
            if (equalsIndex > 0) {
                names.add(trimmed.substring(0, equalsIndex));
            }
        }
    }

    private Optional<String> getCookieValue(HttpServletRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            Optional<String> fromServlet = Arrays.stream(cookies)
                    .filter(cookie -> cookieName.equals(cookie.getName()))
                    .map(Cookie::getValue)
                    .filter(value -> value != null && !value.isBlank())
                    .findFirst();
            if (fromServlet.isPresent()) {
                return fromServlet;
            }
        }

        Optional<String> fromCookieHeader = parseCookieHeader(request.getHeader(HttpHeaders.COOKIE), cookieName);
        if (fromCookieHeader.isPresent()) {
            return fromCookieHeader;
        }

        return parseCookieHeader(request.getHeader("X-Auth-Cookie"), cookieName);
    }

    private static Optional<String> parseCookieHeader(String cookieHeader, String cookieName) {
        if (cookieHeader == null || cookieHeader.isBlank()) {
            return Optional.empty();
        }

        for (String part : cookieHeader.split(";")) {
            String trimmed = part.trim();
            int equalsIndex = trimmed.indexOf('=');
            if (equalsIndex <= 0) {
                continue;
            }
            String name = trimmed.substring(0, equalsIndex);
            if (cookieName.equals(name)) {
                String value = trimmed.substring(equalsIndex + 1);
                if (!value.isBlank()) {
                    return Optional.of(value);
                }
            }
        }

        return Optional.empty();
    }

    private void clearCookie(HttpServletResponse response, String cookieName) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(authCookieProperties.secure())
                .path("/")
                .maxAge(0)
                .sameSite(authCookieProperties.sameSite());

        if (authCookieProperties.domain() != null && !authCookieProperties.domain().isBlank()) {
            builder.domain(authCookieProperties.domain());
        }

        response.addHeader(HttpHeaders.SET_COOKIE, builder.build().toString());
    }

    private void addCookie(
            HttpServletResponse response,
            String cookieName,
            String value,
            int maxAgeSeconds
    ) {
        response.addHeader(HttpHeaders.SET_COOKIE, buildSetCookieHeader(cookieName, value, maxAgeSeconds));
    }

    private String buildSetCookieHeader(String cookieName, String value, int maxAgeSeconds) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(cookieName, value)
                .httpOnly(true)
                .secure(authCookieProperties.secure())
                .path("/")
                .maxAge(maxAgeSeconds)
                .sameSite(authCookieProperties.sameSite());

        if (authCookieProperties.domain() != null && !authCookieProperties.domain().isBlank()) {
            builder.domain(authCookieProperties.domain());
        }

        return builder.build().toString();
    }
}
