package com.leavemanagementsystem.apigateway.Security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gateway MVC does not always forward the browser {@code Cookie} header to downstream services.
 * Copy it to {@value #FORWARDED_COOKIE_HEADER} so Auth Service can authenticate proxied API calls.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class ForwardAuthCookiesFilter extends OncePerRequestFilter {

    public static final String FORWARDED_COOKIE_HEADER = "X-Auth-Cookie";

    private static final String[] AUTH_PATH_PREFIXES = {
            "/api/auth/",
            "/oauth2/",
            "/login/oauth2/",
            "/index.html",
            "/callback.html"
    };

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        for (String prefix : AUTH_PATH_PREFIXES) {
            if (path.startsWith(prefix) || path.equals(prefix)) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        HttpServletResponse responseWrapper = new PreserveMultipleSetCookieResponseWrapper(response);

        String cookieHeader = request.getHeader(HttpHeaders.COOKIE);
        if (cookieHeader == null || cookieHeader.isBlank()) {
            filterChain.doFilter(request, responseWrapper);
            return;
        }

        HttpServletRequest wrappedRequest = new HttpServletRequestWrapper(request) {
            @Override
            public String getHeader(String name) {
                if (FORWARDED_COOKIE_HEADER.equalsIgnoreCase(name)) {
                    return cookieHeader;
                }
                return super.getHeader(name);
            }

            @Override
            public java.util.Enumeration<String> getHeaderNames() {
                List<String> names = new ArrayList<>(Collections.list(super.getHeaderNames()));
                if (names.stream().noneMatch(FORWARDED_COOKIE_HEADER::equalsIgnoreCase)) {
                    names.add(FORWARDED_COOKIE_HEADER);
                }
                return Collections.enumeration(names);
            }
        };

        filterChain.doFilter(wrappedRequest, responseWrapper);
    }

    /**
     * Some proxies call setHeader(Set-Cookie) repeatedly and overwrite earlier cookies.
     * Route those through addHeader so access_token and refresh_token can both reach the browser.
     */
    private static final class PreserveMultipleSetCookieResponseWrapper extends HttpServletResponseWrapper {

        PreserveMultipleSetCookieResponseWrapper(HttpServletResponse response) {
            super(response);
        }

        @Override
        public void setHeader(String name, String value) {
            if (HttpHeaders.SET_COOKIE.equalsIgnoreCase(name)) {
                addHeader(name, value);
                return;
            }
            super.setHeader(name, value);
        }
    }
}
