package com.leavemanagementsystem.authservice.Security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

final class AuthSessionCookieCodec {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private AuthSessionCookieCodec() {
    }

    public record SessionTokens(String accessToken, String refreshToken) {
    }

    static String encode(String accessToken, String refreshToken) {
        try {
            byte[] json = OBJECT_MAPPER.writeValueAsBytes(
                    Map.of("accessToken", accessToken, "refreshToken", refreshToken)
            );
            return Base64.getUrlEncoder().withoutPadding().encodeToString(json);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to encode auth session cookie", exception);
        }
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
