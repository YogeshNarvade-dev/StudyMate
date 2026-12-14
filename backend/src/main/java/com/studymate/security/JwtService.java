package com.studymate.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey key;
    private final long expirationMs;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-ms}") long expirationMs) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalArgumentException("JWT_SECRET must contain at least 32 bytes");
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generate(String email, int tokenVersion) {
        Date now = new Date();
        return Jwts.builder().subject(email).claim("ver", tokenVersion).issuedAt(now)
            .expiration(new Date(now.getTime() + expirationMs))
            .signWith(key).compact();
    }

    public String extractEmail(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token)
            .getPayload().getSubject();
    }

    public boolean isValid(String token, String email, int tokenVersion) {
        try {
            var payload = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            Integer tokenClaim = payload.get("ver", Integer.class);
            return email.equals(payload.getSubject()) && tokenClaim != null && tokenClaim == tokenVersion;
        }
        catch (JwtException | IllegalArgumentException ex) { return false; }
    }
}
