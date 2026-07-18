package ru.example.cloudstorage.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.example.cloudstorage.exception.UnauthorizedException;
import ru.example.cloudstorage.model.UserEntity;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);
    private final SecretKey key;
    private final long expirationMs;

    public JwtUtil(@Value("${app.jwt-secret}") String secretKey,
                   @Value("${app.jwt-expiration-milliseconds:864000000}") long expirationMs) {

        log.info("Initializing JwtUtil");
        if (secretKey == null || secretKey.isBlank()) {
            log.error("JWT Secret key is not configured");
            throw new IllegalStateException("JWT Secret key is not configured");
        }

        byte[] keyBytes = Base64.getDecoder().decode(secretKey);
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
        log.info("JwtUtil initialized successfully");
    }

    public String generateToken(UserEntity user) {
        log.debug("Generating token for user: {}", user.getLogin());
        return Jwts.builder()
                .setSubject(user.getLogin())
                .claim("userId", user.getId())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(key)
                .compact();
    }

    public String validateAndExtractLogin(String token) {
        log.debug("Validating JWT token");
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String login = claims.getSubject();
            log.debug("Token validated for user: {}", login);
            return login;
        } catch (JwtException e) {
            log.debug("Token validation failed: {}", e.getMessage());
            throw new UnauthorizedException("Invalid or expired token");
        }
    }

    public Long extractUserId(String token) {
        log.debug("Extracting userId from token");
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Long userId = claims.get("userId", Long.class);
            log.debug("Extracted userId: {}", userId);
            return userId;
        } catch (JwtException e) {
            log.debug("Token parsing failed: {}", e.getMessage());
            throw new UnauthorizedException("Invalid or expired token");
        }
    }
}