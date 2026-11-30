package com.iiitb.cse513b.project.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iiitb.cse513b.project.common.exception.ForbiddenException;
import com.iiitb.cse513b.project.common.exception.InvalidGoogleTokenException;
import com.iiitb.cse513b.project.security.GoogleTokenVerifier;
import com.iiitb.cse513b.project.security.JwtService;
import com.iiitb.cse513b.project.security.Role;
import com.iiitb.cse513b.project.student.Student;
import com.iiitb.cse513b.project.student.StudentRepository;
import com.iiitb.cse513b.project.user.User;
import com.iiitb.cse513b.project.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private GoogleTokenVerifier googleTokenVerifier;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(googleTokenVerifier, userRepository, studentRepository, jwtService);
        lenient().when(jwtService.getTtlSeconds()).thenReturn(3600L);
        lenient().when(jwtService.issue(anyString(), anyString(), any(Role.class), nullable(Long.class)))
            .thenReturn("signed-token");
    }

    @Test
    void adminUserGetsAdminRoleAndNoStudentId() {
        User admin = new User("admin@test.local", "Portal", "Admin", Role.ADMIN);
        when(googleTokenVerifier.verify("google-token"))
            .thenReturn(new GoogleTokenVerifier.GoogleUser("admin@test.local", "Portal Admin"));
        when(userRepository.findByEmailIgnoreCase("admin@test.local")).thenReturn(Optional.of(admin));

        AuthResponse response = authService.login("google-token");

        assertThat(response.role()).isEqualTo("ADMIN");
        assertThat(response.studentId()).isNull();
        verify(jwtService).issue("admin@test.local", "Portal Admin", Role.ADMIN, null);
    }

    @Test
    void unknownEmailIsForbidden() {
        when(googleTokenVerifier.verify("google-token"))
            .thenReturn(new GoogleTokenVerifier.GoogleUser("unknown@test.local", "Unknown"));
        when(userRepository.findByEmailIgnoreCase("unknown@test.local")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login("google-token"))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("not registered");
    }

    @Test
    void invalidGoogleTokenPropagatesUnauthorizedFailure() {
        when(googleTokenVerifier.verify("bad-token"))
            .thenThrow(new InvalidGoogleTokenException("Invalid Google token."));

        assertThatThrownBy(() -> authService.login("bad-token"))
            .isInstanceOf(InvalidGoogleTokenException.class)
            .hasMessage("Invalid Google token.");
    }
}
