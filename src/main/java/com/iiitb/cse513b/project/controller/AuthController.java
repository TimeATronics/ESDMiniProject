package com.iiitb.cse513b.project.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import com.iiitb.cse513b.project.dto.AuthResponse;
import com.iiitb.cse513b.project.dto.CurrentUserResponse;
import com.iiitb.cse513b.project.dto.GoogleLoginRequest;
import com.iiitb.cse513b.project.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/google")
    public AuthResponse googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        return authService.login(request.idToken());
    }

    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal Jwt jwt) {
        Object rawStudentId = jwt.getClaim("studentId");
        Long studentId = rawStudentId instanceof Number number ? number.longValue() : null;
        return authService.currentUser(
            jwt.getSubject(),
            jwt.getClaimAsString("name"),
            jwt.getClaimAsString("role"),
            studentId
        );
    }
}
