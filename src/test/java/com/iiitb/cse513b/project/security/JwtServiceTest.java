package com.iiitb.cse513b.project.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Jwts;

class JwtServiceTest {

    @Test
    void issuesHs256TokensThatTheResourceServerCanVerify() {
        JwtService jwtService = new JwtService(
            "test-only-secret-key-that-is-long-enough-12345",
            "cse513b-project",
            3600
        );

        String token = jwtService.issue("student@test.local", "Asha Rao", Role.STUDENT, 7L);

        var claims = Jwts.parser()
            .verifyWith(jwtService.getKey())
            .requireIssuer("cse513b-project")
            .build()
            .parseSignedClaims(token);

        assertThat(claims.getHeader().getAlgorithm()).isEqualTo("HS256");
        assertThat(claims.getPayload().getSubject()).isEqualTo("student@test.local");
        assertThat(claims.getPayload().get("role", String.class)).isEqualTo("STUDENT");
        assertThat(claims.getPayload().get("studentId", Long.class)).isEqualTo(7L);
    }
}
