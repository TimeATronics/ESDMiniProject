package com.iiitb.cse513b.project.dto;

import com.iiitb.cse513b.project.entity.Role;

public record UserResponse(
    Long userId,
    String rollNumber,
    String firstName,
    String lastName,
    String email,
    Role role
) {
}
