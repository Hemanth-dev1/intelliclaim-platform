package com.intelliclaim.auth.service;

import com.intelliclaim.auth.model.RefreshToken;
import com.intelliclaim.auth.model.User;
import com.intelliclaim.auth.repository.RefreshTokenRepository;
import com.intelliclaim.auth.security.TokenHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Manages refresh token lifecycle:
 * <ul>
 *   <li>Persists a BCrypt hash of each refresh token in the database</li>
 *   <li>Blacklists tokens in Redis on logout (fast, ephemeral)</li>
 * </ul>
 */
@Service
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);

    private final RefreshTokenRepository refreshTokenRepository;
    private final StringRedisTemplate redisTemplate;
    private final String blacklistPrefix;
    private final long refreshTokenExpirationMs;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            StringRedisTemplate redisTemplate,
            @Value("${app.redis.refresh-token-blacklist-prefix}") String blacklistPrefix,
            @Value("${app.jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.redisTemplate = redisTemplate;
        this.blacklistPrefix = blacklistPrefix;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    /**
     * Persist a hashed refresh token for the given user.
     */
    @Transactional
    public RefreshToken saveRefreshToken(String tokenHash, User user, Instant expiresAt) {
        var refreshToken = new RefreshToken(tokenHash, user, expiresAt);
        return refreshTokenRepository.save(refreshToken);
    }

    /**
     * Compute the deterministic SHA-256 hash of a raw refresh token.
     */
    public String hashToken(String rawToken) {
        return TokenHasher.sha256Hex(rawToken);
    }

    /**
     * Check whether a given token (by its hash) is valid — exists, not expired, not revoked.
     */
    public boolean isValidRefreshToken(String tokenHash, User user) {
        var opt = refreshTokenRepository.findByTokenHash(tokenHash);
        if (opt.isEmpty()) return false;

        var token = opt.get();
        if (!token.getUser().getId().equals(user.getId())) return false;
        if (token.isRevoked()) return false;
        if (token.getExpiresAt().isBefore(Instant.now())) return false;

        // Also check Redis blacklist
        String blacklisted = redisTemplate.opsForValue().get(blacklistPrefix + tokenHash);
        if (blacklisted != null) return false;

        return true;
    }

    /**
     * Blacklist a refresh token in Redis (called on logout).
     */
    public void blacklistRefreshToken(String tokenHash) {
        String key = blacklistPrefix + tokenHash;
        redisTemplate.opsForValue().set(key, "true", refreshTokenExpirationMs, TimeUnit.MILLISECONDS);
        log.debug("Refresh token blacklisted in Redis: {}...", tokenHash.substring(0, 12));
    }

    /**
     * Revoke a refresh token in the database.
     */
    @Transactional
    public void revokeRefreshToken(String tokenHash) {
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    /**
     * Revoke all refresh tokens for a user (e.g., password change).
     */
    @Transactional
    public void revokeAllUserTokens(Long userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }
}
