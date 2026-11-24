package com.iiitb.cse513b.project.auth;

public record AuthResponse(
    String accessToken,
    String tokenType,
    long expiresIn,
    String email,
    String name,
    String role,
    Long studentId
) {
}
