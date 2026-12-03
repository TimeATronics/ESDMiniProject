package com.iiitb.cse513b.project.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import com.iiitb.cse513b.project.entity.Role;

@Service
public class JwtService {

    private final SecretKey key;
    private final String issuer;
    private final long ttlSeconds;

    public JwtService(
        @Value("${app.jwt.secret}") String secret,
        @Value("${app.jwt.issuer}") String issuer,
        @Value("${app.jwt.ttl-seconds}") long ttlSeconds
    ) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
        this.ttlSeconds = ttlSeconds;
    }

    public String issue(String email, String name, Role role, Long studentId) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
            .subject(email)
            .issuer(issuer)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(ttlSeconds)))
            .claim("name", name)
            .claim("role", role.name());

        if (studentId != null) {
            builder.claim("studentId", studentId);
        }

        return builder.signWith(key, Jwts.SIG.HS256).compact();
    }

    public SecretKey getKey() {
        return key;
    }

    public String getIssuer() {
        return issuer;
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }
}
