package com.iiitb.cse513b.project.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.data.domain.Page;

import com.iiitb.cse513b.project.common.exception.ForbiddenException;
import com.iiitb.cse513b.project.dto.PaymentRequest;
import com.iiitb.cse513b.project.dto.PaymentResponse;
import com.iiitb.cse513b.project.dto.StudentBillResponse;

import jakarta.validation.Valid;
import com.iiitb.cse513b.project.service.StudentFeeService;

@RestController
@RequestMapping("/api/student")
public class StudentFeeController {

    private final StudentFeeService studentFeeService;

    public StudentFeeController(StudentFeeService studentFeeService) {
        this.studentFeeService = studentFeeService;
    }

    @GetMapping("/bills")
    public Page<StudentBillResponse> bills(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "5") int size
    ) {
        return studentFeeService.listBills(studentId(jwt), page, size);
    }

    @GetMapping("/payments")
    public List<PaymentResponse> payments(@AuthenticationPrincipal Jwt jwt) {
        return studentFeeService.listPayments(studentId(jwt));
    }

    @PostMapping("/payments")
    @PreAuthorize("hasRole('STUDENT')")
    public PaymentResponse pay(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PaymentRequest request) {
        return studentFeeService.pay(studentId(jwt), request);
    }

    private Long studentId(Jwt jwt) {
        if (jwt.getClaim("studentId") instanceof Number number) {
            return number.longValue();
        }
        throw new ForbiddenException("A student account is required for this operation.");
    }
}
