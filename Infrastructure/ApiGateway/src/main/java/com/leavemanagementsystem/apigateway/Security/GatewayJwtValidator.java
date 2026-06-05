package com.leavemanagementsystem.apigateway.Security;

import com.leavemanagementsystem.apigateway.Config.GatewayAuthProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

@Component
public class GatewayJwtValidator {

    private final GatewayAuthProperties authProperties;

    public GatewayJwtValidator(GatewayAuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    public Optional<ValidatedJwtUser> validate(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            if (claims.getExpiration() == null || claims.getExpiration().before(new Date())) {
                return Optional.empty();
            }

            String email = claims.getSubject();
            String roles = claims.get("roles", String.class);
            Long userId = extractUserId(claims.get("userId"));

            if (email == null || email.isBlank() || roles == null || roles.isBlank() || userId == null) {
                return Optional.empty();
            }

            return Optional.of(new ValidatedJwtUser(userId, email, roles));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private Long extractUserId(Object userIdClaim) {
        if (userIdClaim instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(authProperties.jwt().secret().getBytes(StandardCharsets.UTF_8));
    }
}
