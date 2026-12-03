package com.iiitb.cse513b.project.service;

import java.util.Locale;

import org.springframework.stereotype.Service;

import com.iiitb.cse513b.project.common.exception.ForbiddenException;
import com.iiitb.cse513b.project.security.GoogleTokenVerifier;
import com.iiitb.cse513b.project.security.JwtService;
import com.iiitb.cse513b.project.entity.Role;
import com.iiitb.cse513b.project.entity.Student;
import com.iiitb.cse513b.project.repository.StudentRepository;
import com.iiitb.cse513b.project.entity.User;
import com.iiitb.cse513b.project.repository.UserRepository;
import com.iiitb.cse513b.project.dto.AuthResponse;
import com.iiitb.cse513b.project.dto.CurrentUserResponse;

@Service
public class AuthService {

    private final GoogleTokenVerifier googleTokenVerifier;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final JwtService jwtService;

    public AuthService(
        GoogleTokenVerifier googleTokenVerifier,
        UserRepository userRepository,
        StudentRepository studentRepository,
        JwtService jwtService
    ) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.jwtService = jwtService;
    }

    public AuthResponse login(String idToken) {
        GoogleTokenVerifier.GoogleUser googleUser = googleTokenVerifier.verify(idToken);
        String email = googleUser.email().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ForbiddenException("This Google account is not registered."));

        Long studentId = null;
        if (user.getRole() == Role.STUDENT) {
            studentId = studentRepository.findById(user.getUserId())
                .map(Student::getStudentId)
                .orElseGet(() -> user.getStudent() == null ? null : user.getStudent().getStudentId());
            if (studentId == null) {
                throw new ForbiddenException("This student record is incomplete.");
            }
        }

        String token = jwtService.issue(user.getEmail(), user.getFullName(), user.getRole(), studentId);

        return new AuthResponse(
            token,
            "Bearer",
            jwtService.getTtlSeconds(),
            user.getEmail(),
            user.getFullName(),
            user.getRole().name(),
            studentId
        );
    }

    public CurrentUserResponse currentUser(String email, String name, String role, Long studentId) {
        return new CurrentUserResponse(email, name, role, studentId);
    }
}
