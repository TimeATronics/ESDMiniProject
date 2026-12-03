package com.iiitb.cse513b.project.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.iiitb.cse513b.project.dto.AdminBillResponse;
import com.iiitb.cse513b.project.dto.AdminPaymentResponse;
import com.iiitb.cse513b.project.dto.AssignBillRequest;
import com.iiitb.cse513b.project.dto.CreateBillRequest;
import com.iiitb.cse513b.project.dto.CreateUserRequest;
import com.iiitb.cse513b.project.dto.UserResponse;
import com.iiitb.cse513b.project.dto.UpdateBillRequest;
import com.iiitb.cse513b.project.dto.UpdatePaymentRequest;
import com.iiitb.cse513b.project.dto.UpdateUserRequest;

import jakarta.validation.Valid;
import com.iiitb.cse513b.project.service.AdminService;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public List<UserResponse> users() {
        return adminService.listUsers();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return adminService.createUser(request);
    }

    @PutMapping("/users/{userId}")
    public UserResponse updateUser(
        @AuthenticationPrincipal Jwt actor,
        @PathVariable Long userId,
        @Valid @RequestBody UpdateUserRequest request
    ) {
        return adminService.updateUser(userId, request, actor.getSubject());
    }

    @DeleteMapping("/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@AuthenticationPrincipal Jwt actor, @PathVariable Long userId) {
        adminService.deleteUser(userId, actor.getSubject());
    }
    @GetMapping("/bills")
    public Page<AdminBillResponse> bills(Pageable pageable) {
        return adminService.listBills(pageable);
    }

    @PostMapping("/bills")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminBillResponse createBill(@AuthenticationPrincipal Jwt actor, @Valid @RequestBody CreateBillRequest request) {
        return adminService.createBill(request, actor.getSubject());
    }

    @PutMapping("/bills/{billId}")
    public AdminBillResponse updateBill(@PathVariable Long billId, @Valid @RequestBody UpdateBillRequest request) {
        return adminService.updateBill(billId, request);
    }

    @DeleteMapping("/bills/{billId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBill(@PathVariable Long billId) {
        adminService.deleteBill(billId);
    }

    @PostMapping("/bills/{billId}/assign")
    public AdminBillResponse assignBill(@PathVariable Long billId, @Valid @RequestBody AssignBillRequest request) {
        return adminService.assignBill(billId, request);
    }

    @DeleteMapping("/bills/{billId}/assignments/{studentId}")
    public AdminBillResponse unassignBill(@PathVariable Long billId, @PathVariable Long studentId) {
        return adminService.unassignBill(billId, studentId);
    }

    @GetMapping("/payments")
    public Page<AdminPaymentResponse> payments(Pageable pageable) {
        return adminService.listPayments(pageable);
    }

    @PutMapping("/payments/{paymentId}")
    public AdminPaymentResponse updatePayment(@PathVariable Long paymentId, @Valid @RequestBody UpdatePaymentRequest request) {
        return adminService.updatePayment(paymentId, request);
    }

    @DeleteMapping("/payments/{paymentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePayment(@PathVariable Long paymentId) {
        adminService.deletePayment(paymentId);
    }
}
