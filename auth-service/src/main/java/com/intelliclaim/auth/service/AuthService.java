package com.intelliclaim.auth.service;

import com.intelliclaim.auth.dto.*;
import com.intelliclaim.auth.model.User;
import com.intelliclaim.auth.repository.UserRepository;
import com.intelliclaim.auth.security.JwtUtil;
import com.intelliclaim.auth.security.TokenHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.refreshTokenService = refreshTokenService;
    }

    // ---------- Register ----------

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered: " + request.getEmail());
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());
        var user = new User(request.getEmail(), passwordHash, request.getRole());
        user = userRepository.save(user);

        log.info("Registered new user: {} with role {}", user.getEmail(), user.getRole());

        return generateAuthResponse(user);
    }

    // ---------- Login ----------

    public AuthResponse login(LoginRequest request) {
        var user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        log.info("User logged in: {}", user.getEmail());

        return generateAuthResponse(user);
    }

    // ---------- Refresh ----------

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String rawToken = request.getRefreshToken();

        // The raw refresh token is structured as "userId.base64random"
        // so we can efficiently look up the user without iterating all tokens.
        String[] parts = rawToken.split("\\.", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid refresh token format");
        }

        Long userId;
        try {
            userId = Long.parseLong(parts[0]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        var user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Deterministic SHA-256 hash for efficient DB lookup
        String tokenHash = TokenHasher.sha256Hex(rawToken);

        if (!refreshTokenService.isValidRefreshToken(tokenHash, user)) {
            throw new IllegalArgumentException("Refresh token is invalid, expired, or revoked");
        }

        // Revoke old refresh token (rotation — prevents replay)
        refreshTokenService.revokeRefreshToken(tokenHash);

        log.info("Token refreshed for user: {}", user.getEmail());

        return generateAuthResponse(user);
    }

    // ---------- Logout ----------

    @Transactional
    public void logout(LogoutRequest request) {
        String rawToken = request.getRefreshToken();
        String tokenHash = TokenHasher.sha256Hex(rawToken);

        // Blacklist in Redis for fast lookup
        refreshTokenService.blacklistRefreshToken(tokenHash);

        // Revoke in DB
        refreshTokenService.revokeRefreshToken(tokenHash);

        log.info("User logged out, refresh token revoked");
    }

    // ---------- Helpers ----------

    private AuthResponse generateAuthResponse(User user) {
        String accessToken = jwtUtil.generateAccessToken(
                user.getId(), user.getEmail(), user.getRole().name());
        String rawRefreshToken = jwtUtil.generateRefreshToken();

        // Deterministic SHA-256 hash for efficient DB lookup on refresh
        String refreshTokenHash = TokenHasher.sha256Hex(rawRefreshToken);

        // Persist the hashed refresh token
        Instant refreshExpiry = Instant.now()
                .plusMillis(jwtUtil.getRefreshTokenExpirationMs());
        refreshTokenService.saveRefreshToken(refreshTokenHash, user, refreshExpiry);

        // Include user ID in the raw refresh token for efficient lookups
        String encodedRefreshToken = user.getId() + "." + rawRefreshToken;

        return new AuthResponse(
                accessToken,
                encodedRefreshToken,
                jwtUtil.getAccessTokenExpirationMs(),
                user.getId(),
                user.getEmail(),
                user.getRole()
        );
    }
}
