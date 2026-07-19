package com.intelliclaim.auth.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Utility for deterministic hashing of refresh tokens using SHA-256.
 * <p>
 * BCrypt is intentionally non-deterministic (random salt per call) and
 * therefore unsuitable for token lookup use cases. For refresh tokens we
 * need a consistent hash so that {@code hash(token) == storedHash} can
 * be matched in a database query.
 */
public final class TokenHasher {

    private static final String ALGORITHM = "SHA-256";

    private TokenHasher() {}

    /**
     * Compute the SHA-256 hex digest of the input string.
     */
    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed to be available in every JVM
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
