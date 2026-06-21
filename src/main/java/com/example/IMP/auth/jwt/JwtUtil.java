package com.example.IMP.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Creates and verifies signed JWTs (HMAC-SHA256).
 *
 * <p>A token carries {@code subject = email} plus a {@code userId} claim, and
 * expires after a configurable lifetime. The signing secret comes from
 * configuration ({@code jwt.secret}) — never hardcoded here — so it can be
 * overridden per environment via the {@code JWT_SECRET} env var.
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expirationMs;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration-ms}") long expirationMs) {
        // HS256 requires a key of at least 256 bits (32 bytes).
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    /** Builds a signed token for the given user. */
    public String generateToken(Long userId, String email) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
            .subject(email)
            .claim("userId", userId)
            .claim("email", email)
            .issuedAt(new Date(now))
            .expiration(new Date(now + expirationMs))
            .signWith(key, Jwts.SIG.HS256)   // pin HS256 for a deterministic header
            .compact();
    }

    /**
     * Verifies the signature + expiration and returns the claims.
     *
     * @throws io.jsonwebtoken.ExpiredJwtException if the token has expired
     * @throws io.jsonwebtoken.JwtException        if the token is malformed or the signature is invalid
     */
    public Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public String getEmail(String token) {
        return parseClaims(token).getSubject();
    }

    public Long getUserId(String token) {
        Object value = parseClaims(token).get("userId");
        return (value == null) ? null : ((Number) value).longValue();
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
