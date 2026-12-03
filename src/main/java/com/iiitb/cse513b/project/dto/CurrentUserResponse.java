package com.iiitb.cse513b.project.dto;

public record CurrentUserResponse(
    String email,
    String name,
    String role,
    Long studentId
) {
}
