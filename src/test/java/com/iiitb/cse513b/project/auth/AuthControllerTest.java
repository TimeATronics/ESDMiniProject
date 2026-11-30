package com.iiitb.cse513b.project.auth;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.iiitb.cse513b.project.common.exception.InvalidGoogleTokenException;
import com.iiitb.cse513b.project.security.GoogleTokenVerifier;
import com.iiitb.cse513b.project.security.Role;
import com.iiitb.cse513b.project.student.Student;
import com.iiitb.cse513b.project.student.StudentRepository;
import com.iiitb.cse513b.project.common.AccountFactory;
import com.iiitb.cse513b.project.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountFactory accounts;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    @BeforeEach
    void setUp() {
        studentRepository.deleteAll();
        userRepository.deleteAll();
        accounts.student("MT3001", "Asha", "Rao", "student@test.local");
    }

    @Test
    void registeredStudentCanExchangeGoogleCredentialForAppToken() throws Exception {
        when(googleTokenVerifier.verify("google-token"))
            .thenReturn(new GoogleTokenVerifier.GoogleUser("student@test.local", "Asha Rao"));

        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"idToken": "google-token"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.role").value("STUDENT"))
            .andExpect(jsonPath("$.email").value("student@test.local"))
            .andExpect(jsonPath("$.accessToken", not(blankOrNullString())));
    }

    @Test
    void registeredAdminAccountGetsAdminToken() throws Exception {
        accounts.admin("Portal", "Admin", "admin@test.local");
        when(googleTokenVerifier.verify("admin-token"))
            .thenReturn(new GoogleTokenVerifier.GoogleUser("admin@test.local", "Portal Admin"));

        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"idToken": "admin-token"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ADMIN"))
            .andExpect(jsonPath("$.studentId").doesNotExist());
    }

    @Test
    void unregisteredGoogleEmailIsForbidden() throws Exception {
        when(googleTokenVerifier.verify("unknown-token"))
            .thenReturn(new GoogleTokenVerifier.GoogleUser("unknown@test.local", "Unknown"));

        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"idToken": "unknown-token"}
                    """))
            .andExpect(status().isForbidden());
    }

    @Test
    void invalidGoogleTokenIsUnauthorized() throws Exception {
        when(googleTokenVerifier.verify("bad-token"))
            .thenThrow(new InvalidGoogleTokenException("Invalid Google token."));

        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"idToken": "bad-token"}
                    """))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void missingCredentialFailsValidation() throws Exception {
        mockMvc.perform(post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"idToken": ""}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.idToken").exists());
    }

    @Test
    void currentUserComesFromTheAppJwt() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                .with(jwt()
                    .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_STUDENT"))
                    .jwt(jwt -> jwt
                        .subject("student@test.local")
                        .claim("name", "Asha Rao")
                        .claim("role", "STUDENT")
                        .claim("studentId", 1L))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("student@test.local"))
            .andExpect(jsonPath("$.role").value("STUDENT"))
            .andExpect(jsonPath("$.studentId").value(1));
    }
}
