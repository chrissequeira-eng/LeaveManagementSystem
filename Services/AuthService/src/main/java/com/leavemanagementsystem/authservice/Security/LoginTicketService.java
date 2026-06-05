package com.leavemanagementsystem.authservice.Security;

import com.leavemanagementsystem.authservice.Config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/**
 * Short-lived signed ticket for the establish-session step (no Redis).
 */
@Service
@RequiredArgsConstructor
public class LoginTicketService {

    private static final String LOGIN_TICKET_TYPE = "login_ticket";
    private static final long TICKET_TTL_SECONDS = 120;

    private final JwtProperties jwtProperties;

    public String createTicket(String accessToken, String refreshToken) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claim("type", LOGIN_TICKET_TYPE)
                .claim("access", accessToken)
                .claim("refresh", refreshToken)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(TICKET_TTL_SECONDS)))
                .signWith(getSigningKey())
                .compact();
    }

    public Optional<AuthSessionCookieCodec.SessionTokens> consumeTicket(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return Optional.empty();
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(ticket)
                    .getPayload();

            if (!LOGIN_TICKET_TYPE.equals(claims.get("type", String.class))) {
                return Optional.empty();
            }

            String accessToken = claims.get("access", String.class);
            String refreshToken = claims.get("refresh", String.class);
            if (accessToken == null || accessToken.isBlank() || refreshToken == null || refreshToken.isBlank()) {
                return Optional.empty();
            }

            return Optional.of(new AuthSessionCookieCodec.SessionTokens(accessToken, refreshToken));
        } catch (JwtException | IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
    }
}
