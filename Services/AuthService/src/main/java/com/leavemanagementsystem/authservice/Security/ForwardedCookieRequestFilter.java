package com.leavemanagementsystem.authservice.Security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.stream.Stream;

/**
 * When called via API Gateway, the browser Cookie header may arrive as {@code X-Auth-Cookie}.
 * Tomcat needs {@code Cookie} (e.g. JSESSIONID) for {@link HttpServletRequest#getSession()}.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ForwardedCookieRequestFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String cookieHeader = request.getHeader(HttpHeaders.COOKIE);
        String forwardedCookieHeader = request.getHeader("X-Auth-Cookie");

        if (forwardedCookieHeader != null
                && !forwardedCookieHeader.isBlank()
                && (cookieHeader == null || cookieHeader.isBlank())) {
            filterChain.doFilter(new CookieHeaderRequestWrapper(request, forwardedCookieHeader), response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static final class CookieHeaderRequestWrapper extends HttpServletRequestWrapper {

        private final String cookieHeader;

        CookieHeaderRequestWrapper(HttpServletRequest request, String cookieHeader) {
            super(request);
            this.cookieHeader = cookieHeader;
        }

        @Override
        public String getHeader(String name) {
            if (HttpHeaders.COOKIE.equalsIgnoreCase(name)) {
                return cookieHeader;
            }
            return super.getHeader(name);
        }

        @Override
        public Cookie[] getCookies() {
            Cookie[] fromHeader = parseCookies(cookieHeader);
            if (fromHeader.length > 0) {
                return fromHeader;
            }
            return super.getCookies();
        }

        private static Cookie[] parseCookies(String header) {
            if (header == null || header.isBlank()) {
                return new Cookie[0];
            }

            return Stream.of(header.split(";"))
                    .map(String::trim)
                    .filter(part -> part.contains("="))
                    .map(part -> {
                        int index = part.indexOf('=');
                        String name = part.substring(0, index);
                        String value = part.substring(index + 1);
                        Cookie cookie = new Cookie(name, value);
                        cookie.setPath("/");
                        return cookie;
                    })
                    .toArray(Cookie[]::new);
        }
    }
}
