package com.iiitb.cse513b.project.admin;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iiitb.cse513b.project.billing.BillAssignmentRepository;
import com.iiitb.cse513b.project.billing.BillRepository;
import com.iiitb.cse513b.project.common.AccountFactory;
import com.iiitb.cse513b.project.payment.StudentPaymentRepository;
import com.iiitb.cse513b.project.student.Student;
import com.iiitb.cse513b.project.student.StudentRepository;
import com.iiitb.cse513b.project.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminApiTest {

    private static final String ACTOR = "admin@test.local";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountFactory accounts;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private BillAssignmentRepository assignmentRepository;

    @Autowired
    private StudentPaymentRepository paymentRepository;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        assignmentRepository.deleteAll();
        billRepository.deleteAll();
        studentRepository.deleteAll();
        userRepository.deleteAll();
        accounts.admin("Portal", "Admin", ACTOR);
    }

    @Test
    void adminCanCreateStudentAndDuplicateEmailConflicts() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "rollNumber", "MT2001",
            "firstName", "New",
            "lastName", "Student",
            "email", "new.student@test.local",
            "role", "STUDENT"
        ));

        mockMvc.perform(post("/api/admin/users")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.rollNumber").value("MT2001"))
            .andExpect(jsonPath("$.email").value("new.student@test.local"))
            .andExpect(jsonPath("$.role").value("STUDENT"));

        mockMvc.perform(post("/api/admin/users")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict());
    }

    @Test
    void invalidStudentEmailReturnsFieldError() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "rollNumber", "MT2002",
            "firstName", "Bad",
            "lastName", "Email",
            "email", "not-an-email",
            "role", "STUDENT"
        ));

        mockMvc.perform(post("/api/admin/users")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void adminCreatesBillAndAssignsStudent() throws Exception {
        Student student = accounts.student("MT2003", "Bill", "Owner", "bill.owner@test.local");

        String body = objectMapper.writeValueAsString(Map.of(
            "description", "Semester Fee",
            "amount", new BigDecimal("2500.00"),
            "billDate", LocalDate.now().toString(),
            "deadline", LocalDate.now().plusDays(30).toString(),
            "studentIds", List.of(student.getStudentId())
        ));

        mockMvc.perform(post("/api/admin/bills")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.description").value("Semester Fee"))
            .andExpect(jsonPath("$.assignedStudentCount").value(1));

        mockMvc.perform(get("/api/admin/bills").with(adminJwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].assignedStudentCount").value(1));
    }

    @Test
    void deadlineBeforeBillDateIsRejected() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "description", "Bad dates",
            "amount", new BigDecimal("100.00"),
            "billDate", LocalDate.now().toString(),
            "deadline", LocalDate.now().minusDays(1).toString(),
            "studentIds", List.of()
        ));

        mockMvc.perform(post("/api/admin/bills")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest());
    }

    @Test
    void assigningUnknownStudentReturnsNotFound() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "description", "Unknown owner",
            "amount", new BigDecimal("100.00"),
            "billDate", LocalDate.now().toString(),
            "deadline", LocalDate.now().plusDays(1).toString(),
            "studentIds", List.of(999999L)
        ));

        mockMvc.perform(post("/api/admin/bills")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isNotFound());
    }

    @Test
    void studentCannotReadAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/payments").with(studentJwt()))
            .andExpect(status().isForbidden());
    }

    private RequestPostProcessor adminJwt() {
        return jwt()
            .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
            .jwt(jwt -> jwt
                .subject(ACTOR)
                .claim("role", "ADMIN"));
    }

    private RequestPostProcessor studentJwt() {
        return jwt()
            .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))
            .jwt(jwt -> jwt
                .subject("student@test.local")
                .claim("role", "STUDENT")
                .claim("studentId", 1L));
    }
}
