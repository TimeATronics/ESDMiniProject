package com.iiitb.cse513b.project.auth;

public record CurrentUserResponse(
    String email,
    String name,
    String role,
    Long studentId
) {
}
