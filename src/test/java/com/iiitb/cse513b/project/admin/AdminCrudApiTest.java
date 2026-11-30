package com.iiitb.cse513b.project.admin;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import com.iiitb.cse513b.project.billing.Bill;
import com.iiitb.cse513b.project.billing.BillAssignment;
import com.iiitb.cse513b.project.billing.BillAssignmentRepository;
import com.iiitb.cse513b.project.billing.BillRepository;
import com.iiitb.cse513b.project.common.AccountFactory;
import com.iiitb.cse513b.project.payment.StudentPayment;
import com.iiitb.cse513b.project.payment.StudentPaymentRepository;
import com.iiitb.cse513b.project.security.Role;
import com.iiitb.cse513b.project.student.Student;
import com.iiitb.cse513b.project.student.StudentRepository;
import com.iiitb.cse513b.project.user.User;
import com.iiitb.cse513b.project.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminCrudApiTest {

    private static final String ACTOR = "main.admin@test.local";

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
    private AdminRepository adminRepository;

    @Autowired
    private StudentPaymentRepository paymentRepository;

    private Admin actorAdmin;
    private Student student;
    private Student other;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        assignmentRepository.deleteAll();
        billRepository.deleteAll();
        studentRepository.deleteAll();
        userRepository.deleteAll();

        User actorUser = accounts.admin("Main", "Admin", ACTOR);
        actorAdmin = adminRepository.findById(actorUser.getUserId()).orElseThrow();

        student = accounts.student("MT3001", "Asha", "Rao", "asha@test.local");
        other = accounts.student("MT3002", "Bala", "Iyer", "bala@test.local");
    }

    @Test
    void adminCanUpdateStudentDetails() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "rollNumber", "MT3999",
            "firstName", "Asha",
            "lastName", "Rao-Updated",
            "email", "asha.updated@test.local",
            "role", "STUDENT"
        ));

        mockMvc.perform(put("/api/admin/users/{id}", student.getStudentId())
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rollNumber").value("MT3999"))
            .andExpect(jsonPath("$.lastName").value("Rao-Updated"))
            .andExpect(jsonPath("$.email").value("asha.updated@test.local"))
            .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void updatingToAnotherStudentsEmailConflicts() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "rollNumber", "MT3001",
            "firstName", "Asha",
            "lastName", "Rao",
            "email", "bala@test.local",
            "role", "STUDENT"
        ));

        mockMvc.perform(put("/api/admin/users/{id}", student.getStudentId())
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict());
    }

    @Test
    void adminCanDeleteUnusedAccountAndMissingAccountIsNotFound() throws Exception {
        mockMvc.perform(delete("/api/admin/users/{id}", student.getStudentId()).with(adminJwt()))
            .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/admin/users/{id}", student.getStudentId()).with(adminJwt()))
            .andExpect(status().isNotFound());
    }

    @Test
    void studentWithAssignedBillCannotBeDeleted() throws Exception {
        Bill bill = billRepository.save(new Bill("Fee", new BigDecimal("100.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        assignmentRepository.save(new BillAssignment(student, bill));

        mockMvc.perform(delete("/api/admin/users/{id}", student.getStudentId()).with(adminJwt()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", containsString("assigned bills")));
    }

    @Test
    void adminCannotDeleteOrDemoteThemselvesAndLastAdminStays() throws Exception {
        User actor = userRepository.findByEmailIgnoreCase(ACTOR).orElseThrow();

        mockMvc.perform(delete("/api/admin/users/{id}", actor.getUserId()).with(adminJwt()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", containsString("your own account")));

        String body = objectMapper.writeValueAsString(Map.of(
            "rollNumber", "MT7000",
            "firstName", "Main",
            "lastName", "Admin",
            "email", ACTOR,
            "role", "STUDENT"
        ));

        mockMvc.perform(put("/api/admin/users/{id}", actor.getUserId())
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", containsString("own admin role")));
    }

    @Test
    void adminCanCreateAnAdminAccount() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "firstName", "Second",
            "lastName", "Admin",
            "email", "second.admin@test.local",
            "role", "ADMIN"
        ));

        mockMvc.perform(post("/api/admin/users")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("ADMIN"))
            .andExpect(jsonPath("$.rollNumber").doesNotExist());
    }

    @Test
    void billRemembersTheAdminWhoRaisedIt() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "description", "Lab Fee",
            "amount", new BigDecimal("500.00"),
            "billDate", LocalDate.now().toString(),
            "deadline", LocalDate.now().plusDays(10).toString(),
            "studentIds", List.of(student.getStudentId())
        ));

        mockMvc.perform(post("/api/admin/bills")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.createdBy").value("Main Admin"));
    }

    @Test
    void adminCanUpdateBillWhenNewAmountCoversCollectedPayments() throws Exception {
        Bill bill = billRepository.save(new Bill("Fee", new BigDecimal("1000.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        paymentRepository.save(new StudentPayment(student, bill, new BigDecimal("400.00"), LocalDateTime.now(), "Part"));

        String body = objectMapper.writeValueAsString(Map.of(
            "description", "Fee revised",
            "amount", new BigDecimal("900.00"),
            "billDate", LocalDate.now().toString(),
            "deadline", LocalDate.now().plusDays(10).toString()
        ));

        mockMvc.perform(put("/api/admin/bills/{id}", bill.getBillId())
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.description").value("Fee revised"))
            .andExpect(jsonPath("$.amount").value(900.00));
    }

    @Test
    void billAmountBelowCollectedPaymentsIsRejected() throws Exception {
        Bill bill = billRepository.save(new Bill("Fee", new BigDecimal("1000.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        paymentRepository.save(new StudentPayment(student, bill, new BigDecimal("400.00"), LocalDateTime.now(), "Part"));

        String body = objectMapper.writeValueAsString(Map.of(
            "description", "Too low",
            "amount", new BigDecimal("300.00"),
            "billDate", LocalDate.now().toString(),
            "deadline", LocalDate.now().plusDays(10).toString()
        ));

        mockMvc.perform(put("/api/admin/bills/{id}", bill.getBillId())
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", containsString("already collected")));
    }

    @Test
    void deletingBillWithPaymentsIsRejectedButUnpaidBillIsRemovedWithAssignments() throws Exception {
        Bill paidBill = billRepository.save(new Bill("Paid", new BigDecimal("100.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        Bill unpaidBill = billRepository.save(new Bill("Unpaid", new BigDecimal("200.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        assignmentRepository.save(new BillAssignment(student, paidBill));
        assignmentRepository.save(new BillAssignment(student, unpaidBill));
        paymentRepository.save(new StudentPayment(student, paidBill, new BigDecimal("50.00"), LocalDateTime.now(), "Part"));

        mockMvc.perform(delete("/api/admin/bills/{id}", paidBill.getBillId()).with(adminJwt()))
            .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/admin/bills/{id}", unpaidBill.getBillId()).with(adminJwt()))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/admin/bills").with(adminJwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].description").value("Paid"));
    }

    @Test
    void assigningAndUnassigningAStudentUpdatesTheCount() throws Exception {
        Bill bill = billRepository.save(new Bill("Fee", new BigDecimal("500.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        String body = objectMapper.writeValueAsString(Map.of("studentIds", List.of(student.getStudentId(), other.getStudentId())));

        mockMvc.perform(post("/api/admin/bills/{id}/assign", bill.getBillId())
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.assignedStudentCount").value(2));

        mockMvc.perform(delete("/api/admin/bills/{id}/assignments/{studentId}", bill.getBillId(), student.getStudentId())
                .with(adminJwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.assignedStudentCount").value(1));
    }

    @Test
    void removingAssignmentWithPaymentsIsRejected() throws Exception {
        Bill bill = billRepository.save(new Bill("Fee", new BigDecimal("500.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        assignmentRepository.save(new BillAssignment(student, bill));
        paymentRepository.save(new StudentPayment(student, bill, new BigDecimal("100.00"), LocalDateTime.now(), "Part"));

        mockMvc.perform(delete("/api/admin/bills/{id}/assignments/{studentId}", bill.getBillId(), student.getStudentId())
                .with(adminJwt()))
            .andExpect(status().isConflict());
    }

    @Test
    void adminCanCorrectDateAndNoteAndVoidPayment() throws Exception {
        Bill bill = billRepository.save(new Bill("Fee", new BigDecimal("1000.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        paymentRepository.save(new StudentPayment(student, bill, new BigDecimal("300.00"), LocalDateTime.now(), "Original"));

        StudentPayment payment = paymentRepository.findAll().get(0);
        String body = objectMapper.writeValueAsString(Map.of(
            "paymentDate", LocalDateTime.now().minusHours(1).toString(),
            "description", "Corrected note"
        ));

        mockMvc.perform(put("/api/admin/payments/{id}", payment.getPaymentId())
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(300.00))
            .andExpect(jsonPath("$.description").value("Corrected note"))
            .andExpect(jsonPath("$.edited").value(true));

        mockMvc.perform(delete("/api/admin/payments/{id}", payment.getPaymentId()).with(adminJwt()))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/admin/payments").with(adminJwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void paymentAmountIsIgnoredOnCorrection() throws Exception {
        Bill bill = billRepository.save(new Bill("Fee", new BigDecimal("1000.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        paymentRepository.save(new StudentPayment(student, bill, new BigDecimal("300.00"), LocalDateTime.now(), "First"));

        StudentPayment payment = paymentRepository.findAll().get(0);
        String body = objectMapper.writeValueAsString(Map.of(
            "amount", new BigDecimal("9999.00"),
            "paymentDate", LocalDateTime.now().toString(),
            "description", "Attempted amount change"
        ));

        mockMvc.perform(put("/api/admin/payments/{id}", payment.getPaymentId())
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(300.00));
    }

    @Test
    void adminCannotRecordAPaymentThroughTheStudentRoute() throws Exception {
        Bill bill = billRepository.save(new Bill("Fee", new BigDecimal("1000.00"), LocalDate.now(), LocalDate.now().plusDays(5), actorAdmin));
        BillAssignment assignment = assignmentRepository.save(new BillAssignment(student, bill));

        mockMvc.perform(post("/api/student/payments")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"studentBillId": %d, "amount": 10.00}
                    """.formatted(assignment.getAssignmentId())))
            .andExpect(status().isForbidden());
    }

    @Test
    void studentCannotUseAdminCrudEndpoints() throws Exception {
        mockMvc.perform(delete("/api/admin/users/{id}", other.getStudentId()).with(studentJwt()))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/admin/payments/{id}", 1L).with(studentJwt()))
            .andExpect(status().isForbidden());
    }

    private RequestPostProcessor adminJwt() {
        return jwt()
            .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
            .jwt(jwt -> jwt.subject(ACTOR).claim("role", "ADMIN"));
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
