package com.leavemanagementsystem.apigateway.Security;

import com.leavemanagementsystem.apigateway.Config.GatewayAuthProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
public class JwtCookieValidationFilter extends OncePerRequestFilter {

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_ROLE_HEADER = "X-User-Role";
    public static final String USER_EMAIL_HEADER = "X-User-Email";

    private static final String EMPLOYEES_PATH_PREFIX = "/api/employees";
    private static final String LEAVES_PATH_PREFIX = "/api/leaves";

    private final GatewayAuthProperties authProperties;
    private final GatewayJwtValidator jwtValidator;

    public JwtCookieValidationFilter(
            GatewayAuthProperties authProperties,
            GatewayJwtValidator jwtValidator
    ) {
        this.authProperties = authProperties;
        this.jwtValidator = jwtValidator;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI();
        return !(path.startsWith(EMPLOYEES_PATH_PREFIX) || path.startsWith(LEAVES_PATH_PREFIX));
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        Optional<String> accessToken = getAccessCookieValue(request);
        if (accessToken.isEmpty()) {
            rejectUnauthorized(response, "Missing access token cookie.");
            return;
        }

        Optional<ValidatedJwtUser> validatedUser = jwtValidator.validate(accessToken.get());
        if (validatedUser.isEmpty()) {
            rejectUnauthorized(response, "Invalid or expired access token.");
            return;
        }

        ValidatedJwtUser user = validatedUser.get();
        Cookie[] cookiesWithoutAccessToken = HeaderAndCookieRequestWrapper.removeAccessTokenCookie(
                request,
                authProperties.cookie().accessName()
        );

        Map<String, String> headers = new LinkedHashMap<>();
        headers.put(USER_ID_HEADER, Long.toString(user.userId()));
        headers.put(USER_ROLE_HEADER, user.roles());
        headers.put(USER_EMAIL_HEADER, user.email());

        String cookieHeader = HeaderAndCookieRequestWrapper.buildCookieHeader(cookiesWithoutAccessToken);
        if (cookieHeader == null) {
            headers.put(HttpHeaders.COOKIE, "");
        } else {
            headers.put(HttpHeaders.COOKIE, cookieHeader);
        }

        HttpServletRequest wrappedRequest = new HeaderAndCookieRequestWrapper(
                request,
                headers,
                cookiesWithoutAccessToken
        );

        filterChain.doFilter(wrappedRequest, response);
    }

    private Optional<String> getAccessCookieValue(HttpServletRequest request) {
        Optional<String> direct = findCookieValue(request, authProperties.cookie().accessName());
        if (direct.isPresent()) {
            return direct;
        }

        return findCookieValue(request, authProperties.cookie().sessionName())
                .flatMap(value -> {
                    try {
                        return Optional.of(AuthSessionCookieCodec.decode(value).accessToken());
                    } catch (IllegalArgumentException ignored) {
                        return Optional.empty();
                    }
                });
    }

    private static Optional<String> findCookieValue(HttpServletRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }

        return Arrays.stream(cookies)
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }

    private void rejectUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                """
                {"error":"Unauthorized","message":"%s"}
                """.formatted(message.replace("\"", "\\\""))
        );
    }
}
