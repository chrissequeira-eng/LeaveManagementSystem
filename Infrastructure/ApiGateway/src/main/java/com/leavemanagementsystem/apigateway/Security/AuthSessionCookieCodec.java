package com.leavemanagementsystem.apigateway.Security;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Base64;
import java.util.Map;

/**
 * Decodes the combined {@code auth_session} cookie set by Auth Service (Base64 JSON).
 */
final class AuthSessionCookieCodec {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private AuthSessionCookieCodec() {
    }

    record SessionTokens(String accessToken, String refreshToken) {
    }

    static SessionTokens decode(String encodedValue) {
        try {
            byte[] json = Base64.getUrlDecoder().decode(encodedValue);
            @SuppressWarnings("unchecked")
            Map<String, String> payload = OBJECT_MAPPER.readValue(json, Map.class);
            String accessToken = payload.get("accessToken");
            String refreshToken = payload.get("refreshToken");
            if (accessToken == null || accessToken.isBlank() || refreshToken == null || refreshToken.isBlank()) {
                throw new IllegalArgumentException("Auth session cookie is missing tokens");
            }
            return new SessionTokens(accessToken, refreshToken);
        } catch (IOException | IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid auth session cookie", exception);
        }
    }
}
