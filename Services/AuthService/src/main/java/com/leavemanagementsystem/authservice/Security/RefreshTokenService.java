package com.leavemanagementsystem.authservice.Security;

import com.leavemanagementsystem.authservice.Config.AuthCookieProperties;
import com.leavemanagementsystem.authservice.Entity.RefreshTokenEntity;
import com.leavemanagementsystem.authservice.Repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthCookieProperties authCookieProperties;

    @Transactional
    public String issueToken(String email) {
        String refreshToken = UUID.randomUUID().toString();
        RefreshTokenEntity entity = new RefreshTokenEntity();
        entity.setToken(refreshToken);
        entity.setEmail(email);
        entity.setExpiresAt(Instant.now().plusSeconds(authCookieProperties.refreshMaxAgeSeconds()));
        refreshTokenRepository.save(entity);
        return refreshToken;
    }

    @Transactional(readOnly = true)
    public String consumeAndValidate(String refreshToken) {
        return refreshTokenRepository.findByToken(refreshToken)
                .filter(entity -> entity.getExpiresAt().isAfter(Instant.now()))
                .map(RefreshTokenEntity::getEmail)
                .orElse(null);
    }

    @Transactional
    public void revoke(String refreshToken) {
        refreshTokenRepository.deleteByToken(refreshToken);
    }

    @Transactional
    public String rotate(String oldRefreshToken, String email) {
        revoke(oldRefreshToken);
        return issueToken(email);
    }
}
