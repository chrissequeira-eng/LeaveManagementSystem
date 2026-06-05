package com.leavemanagementsystem.apigateway.Security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.springframework.http.HttpHeaders;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class HeaderAndCookieRequestWrapper extends HttpServletRequestWrapper {

    private final Map<String, String> headers = new LinkedHashMap<>();
    private final Cookie[] cookies;

    HeaderAndCookieRequestWrapper(
            HttpServletRequest request,
            Map<String, String> additionalHeaders,
            Cookie[] cookiesWithoutAccessToken
    ) {
        super(request);
        headers.putAll(additionalHeaders);
        this.cookies = cookiesWithoutAccessToken;
    }

    @Override
    public String getHeader(String name) {
        if (headers.containsKey(name)) {
            String headerValue = headers.get(name);
            if (HttpHeaders.COOKIE.equalsIgnoreCase(name) && (headerValue == null || headerValue.isBlank())) {
                return null;
            }
            return headerValue;
        }
        return super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
        if (headers.containsKey(name)) {
            return Collections.enumeration(List.of(headers.get(name)));
        }
        return super.getHeaders(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
        Set<String> names = new LinkedHashSet<>(headers.keySet());
        Enumeration<String> originalNames = super.getHeaderNames();
        while (originalNames.hasMoreElements()) {
            names.add(originalNames.nextElement());
        }
        return Collections.enumeration(names);
    }

    @Override
    public Cookie[] getCookies() {
        if (cookies == null) {
            return null;
        }
        return cookies.length == 0 ? null : cookies.clone();
    }

    static Cookie[] removeAccessTokenCookie(HttpServletRequest request, String accessCookieName) {
        Cookie[] originalCookies = request.getCookies();
        if (originalCookies == null) {
            return null;
        }

        List<Cookie> remainingCookies = new ArrayList<>();
        for (Cookie cookie : originalCookies) {
            if (!accessCookieName.equals(cookie.getName())) {
                remainingCookies.add(cookie);
            }
        }

        return remainingCookies.toArray(Cookie[]::new);
    }

    static String buildCookieHeader(Cookie[] cookies) {
        if (cookies == null || cookies.length == 0) {
            return null;
        }

        return Arrays.stream(cookies)
                .map(cookie -> cookie.getName() + "=" + cookie.getValue())
                .reduce((left, right) -> left + "; " + right)
                .orElse(null);
    }
}
