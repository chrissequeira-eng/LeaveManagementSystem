package com.leavemanagementsystem.authservice.Security;

import com.leavemanagementsystem.authservice.Entity.User;
import com.leavemanagementsystem.authservice.Repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CookieJwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String[] PUBLIC_GET_PATHS = {
            "/api/auth/google",
            "/api/auth/status",
            "/api/auth/establish-session"
    };

    private static final String[] PUBLIC_POST_PATHS = {
            "/api/auth/refresh",
            "/api/auth/logout"
    };

    private static final String[] OAUTH_PATH_PREFIXES = {
            "/oauth2/",
            "/login/oauth2/"
    };

    private final JwtService jwtService;
    private final AuthCookieService authCookieService;
    private final UserRepository userRepository;

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = resolvePath(request);

        if (HttpMethod.GET.matches(request.getMethod())) {
            for (String publicPath : PUBLIC_GET_PATHS) {
                if (publicPath.equals(path)) {
                    return true;
                }
            }
        }

        if (HttpMethod.POST.matches(request.getMethod())) {
            for (String publicPath : PUBLIC_POST_PATHS) {
                if (publicPath.equals(path)) {
                    return true;
                }
            }
        }

        for (String prefix : OAUTH_PATH_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }

        return false;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        authCookieService.getAccessCookieValue(request).ifPresent(token -> {
            try {
                String email = jwtService.extractUsername(token);
                User user = userRepository.findByEmail(email).orElse(null);

                if (user != null && jwtService.isTokenValid(token, user.getEmail())) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    user.getEmail(),
                                    null,
                                    resolveAuthorities(user.getRoles())
                            );

                    authToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        });

        filterChain.doFilter(request, response);
    }

    private static List<SimpleGrantedAuthority> resolveAuthorities(String roles) {
        if (roles == null || roles.isBlank()) {
            return List.of(new SimpleGrantedAuthority("ROLE_USER"));
        }

        return Arrays.stream(roles.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }

    private static String resolvePath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }
}
