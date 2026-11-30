package com.iiitb.cse513b.project.payment;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import com.iiitb.cse513b.project.billing.Bill;
import com.iiitb.cse513b.project.billing.BillRepository;
import com.iiitb.cse513b.project.billing.BillAssignment;
import com.iiitb.cse513b.project.billing.BillAssignmentRepository;
import com.iiitb.cse513b.project.common.AccountFactory;
import com.iiitb.cse513b.project.student.Student;
import com.iiitb.cse513b.project.admin.AdminRepository;
import com.iiitb.cse513b.project.student.StudentRepository;
import com.iiitb.cse513b.project.user.User;
import com.iiitb.cse513b.project.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentFeeApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountFactory accounts;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private BillAssignmentRepository assignmentRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentPaymentRepository paymentRepository;

    private Student student;
    private BillAssignment studentBill;
    private BillAssignment otherStudentBill;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        assignmentRepository.deleteAll();
        billRepository.deleteAll();
        studentRepository.deleteAll();
        userRepository.deleteAll();

        User actor = accounts.admin("Portal", "Admin", "admin@test.local");
        var creator = adminRepository.findById(actor.getUserId()).orElseThrow();

        student = accounts.student("MT1001", "Asha", "Rao", "student@test.local");
        Student otherStudent = accounts.student("MT1002", "Other", "Student", "other@test.local");

        Bill bill = billRepository.save(new Bill(
            "Semester Fee",
            new BigDecimal("1000.00"),
            LocalDate.now().minusDays(10),
            LocalDate.now().plusDays(10),
            creator
        ));
        Bill otherBill = billRepository.save(new Bill(
            "Library Fine",
            new BigDecimal("500.00"),
            LocalDate.now().minusDays(5),
            LocalDate.now().plusDays(5),
            creator
        ));

        studentBill = assignmentRepository.save(new BillAssignment(student, bill));
        otherStudentBill = assignmentRepository.save(new BillAssignment(otherStudent, otherBill));
        paymentRepository.save(new StudentPayment(
            student,
            bill,
            new BigDecimal("250.00"),
            LocalDateTime.now().minusDays(1),
            "First instalment"
        ));
    }

    @Test
    void studentSeesOnlyTheirOwnBills() throws Exception {
        mockMvc.perform(get("/api/student/bills").with(studentJwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].studentBillId").value(studentBill.getAssignmentId()))
            .andExpect(jsonPath("$.content[0].description").value("Semester Fee"))
            .andExpect(jsonPath("$.content[0].paidAmount").value(250.00))
            .andExpect(jsonPath("$.content[0].outstandingAmount").value(750.00))
            .andExpect(jsonPath("$.content[0].overdue").value(false));
    }

    @Test
    void paymentReducesOutstandingAndAppearsInHistory() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "studentBillId", studentBill.getAssignmentId(),
            "amount", new BigDecimal("100.00"),
            "description", "Second instalment"
        ));

        mockMvc.perform(post("/api/student/payments")
                .with(studentJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(100.00))
            .andExpect(jsonPath("$.billDescription").value("Semester Fee"));

        mockMvc.perform(get("/api/student/bills").with(studentJwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].outstandingAmount").value(650.00));

        mockMvc.perform(get("/api/student/payments").with(studentJwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void settledBillLeavesTheDueList() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "studentBillId", studentBill.getAssignmentId(),
            "amount", new BigDecimal("750.00")
        ));

        mockMvc.perform(post("/api/student/payments")
                .with(studentJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/student/bills").with(studentJwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)));

        mockMvc.perform(get("/api/student/payments").with(studentJwt()))
            .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void overpaymentIsRejectedWithBadRequest() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "studentBillId", studentBill.getAssignmentId(),
            "amount", new BigDecimal("800.00")
        ));

        mockMvc.perform(post("/api/student/payments")
                .with(studentJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message", containsString("outstanding")));
    }

    @Test
    void zeroAmountAndMissingBillAreRejectedByValidation() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "studentBillId", studentBill.getAssignmentId(),
            "amount", BigDecimal.ZERO
        ));

        mockMvc.perform(post("/api/student/payments")
                .with(studentJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.amount").exists());
    }

    @Test
    void payingAnotherStudentsBillIsNotFound() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "studentBillId", otherStudentBill.getAssignmentId(),
            "amount", new BigDecimal("10.00")
        ));

        mockMvc.perform(post("/api/student/payments")
                .with(studentJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isNotFound());
    }

    @Test
    void settledBillRejectsAnotherPayment() throws Exception {
        paymentRepository.save(new StudentPayment(
            student,
            studentBill.getBill(),
            new BigDecimal("750.00"),
            LocalDateTime.now(),
            "Final instalment"
        ));

        String body = objectMapper.writeValueAsString(Map.of(
            "studentBillId", studentBill.getAssignmentId(),
            "amount", new BigDecimal("10.00")
        ));

        mockMvc.perform(post("/api/student/payments")
                .with(studentJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", containsString("settled")));
    }

    @Test
    void studentCannotUseAdminEndpointsAndAnonymousCannotReadBills() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(studentJwt()))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/student/bills"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/student/payments")
                .with(studentJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{not-json"))
            .andExpect(status().isBadRequest());
    }

    private RequestPostProcessor studentJwt() {
        return jwt()
            .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))
            .jwt(jwt -> jwt
                .subject(student.getEmail())
                .claim("role", "STUDENT")
                .claim("studentId", student.getStudentId()));
    }
}
