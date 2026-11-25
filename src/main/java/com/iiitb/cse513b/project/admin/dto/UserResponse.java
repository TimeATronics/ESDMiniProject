package com.iiitb.cse513b.project.admin.dto;

import com.iiitb.cse513b.project.security.Role;

public record UserResponse(
    Long userId,
    String rollNumber,
    String firstName,
    String lastName,
    String email,
    Role role
) {
}
