package com.iiitb.cse513b.project.admin.dto;

import com.iiitb.cse513b.project.security.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
    @Size(max = 20, message = "Roll number must be at most 20 characters.")
    String rollNumber,

    @NotBlank(message = "First name is required.")
    @Size(max = 60, message = "First name must be at most 60 characters.")
    String firstName,

    @NotBlank(message = "Last name is required.")
    @Size(max = 60, message = "Last name must be at most 60 characters.")
    String lastName,

    @NotBlank(message = "Email is required.")
    @Email(message = "Email must be valid.")
    @Size(max = 120, message = "Email must be at most 120 characters.")
    String email,

    @NotNull(message = "Role is required.")
    Role role
) {
}
