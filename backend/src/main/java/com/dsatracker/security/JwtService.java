package com.dsatracker.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final String DEV_SECRET = "dev-only-secret-change-me-dev-only-secret-change-me";

    private final SecretKey key;
    private final Duration lifetime;

    public JwtService(JwtProperties props) {
        String secret = props.secret();
        if (secret == null || secret.isBlank()) {
            if (props.requireSecret()) {
                throw new IllegalStateException("JWT_SECRET is not set. Set it to a random string of at least 32 characters.");
            }
            log.warn("JWT_SECRET is not set; using an insecure development secret. Do not do this in production.");
            secret = DEV_SECRET;
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters long.");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.lifetime = Duration.ofDays(props.expirationDays());
    }

    public String issue(long userId) {
        Date now = new Date();
        return Jwts.builder()
                .subject(Long.toString(userId))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + lifetime.toMillis()))
                .signWith(key)
                .compact();
    }

    /** @return the user id, or null if the token is missing, malformed, expired or badly signed */
    public Long parseUserId(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            return Long.valueOf(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
