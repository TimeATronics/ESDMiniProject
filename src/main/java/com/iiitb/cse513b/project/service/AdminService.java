package com.iiitb.cse513b.project.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.iiitb.cse513b.project.dto.AdminBillResponse;
import com.iiitb.cse513b.project.dto.AdminPaymentResponse;
import com.iiitb.cse513b.project.dto.AssignBillRequest;
import com.iiitb.cse513b.project.dto.CreateBillRequest;
import com.iiitb.cse513b.project.dto.CreateUserRequest;
import com.iiitb.cse513b.project.dto.UpdateUserRequest;
import com.iiitb.cse513b.project.dto.UserResponse;
import com.iiitb.cse513b.project.dto.UpdateBillRequest;
import com.iiitb.cse513b.project.dto.UpdatePaymentRequest;
import com.iiitb.cse513b.project.entity.Bill;
import com.iiitb.cse513b.project.repository.BillRepository;
import com.iiitb.cse513b.project.entity.BillAssignment;
import com.iiitb.cse513b.project.repository.BillAssignmentRepository;
import com.iiitb.cse513b.project.common.exception.BadRequestException;
import com.iiitb.cse513b.project.common.exception.ConflictException;
import com.iiitb.cse513b.project.common.exception.ResourceNotFoundException;
import com.iiitb.cse513b.project.entity.StudentPayment;
import com.iiitb.cse513b.project.repository.StudentPaymentRepository;
import com.iiitb.cse513b.project.entity.Role;
import com.iiitb.cse513b.project.entity.Student;
import com.iiitb.cse513b.project.repository.StudentRepository;
import com.iiitb.cse513b.project.entity.User;
import com.iiitb.cse513b.project.repository.UserRepository;
import com.iiitb.cse513b.project.entity.Admin;
import com.iiitb.cse513b.project.repository.AdminRepository;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AdminRepository adminRepository;
    private final BillRepository billRepository;
    private final BillAssignmentRepository assignmentRepository;
    private final StudentPaymentRepository paymentRepository;

    public AdminService(
        UserRepository userRepository,
        StudentRepository studentRepository,
        AdminRepository adminRepository,
        BillRepository billRepository,
        BillAssignmentRepository assignmentRepository,
        StudentPaymentRepository paymentRepository
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.adminRepository = adminRepository;
        this.billRepository = billRepository;
        this.assignmentRepository = assignmentRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAllByOrderByRoleAscFirstNameAsc()
            .stream()
            .map(this::toUserResponse)
            .toList();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }

        User user = new User(
            email,
            request.firstName().trim(),
            request.lastName().trim(),
            request.role()
        );

        if (request.role() == Role.ADMIN) {
            user.addAdminProfile();
        } else {
            String rollNumber = request.rollNumber().trim();
            if (studentRepository.existsByRollNumberIgnoreCase(rollNumber)) {
                throw new ConflictException("A student with this roll number already exists.");
            }
            user.addStudentProfile(rollNumber);
        }

        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUser(Long userId, UpdateUserRequest request, String actorEmail) {
        User user = findUser(userId);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCaseAndUserIdNot(email, userId)) {
            throw new ConflictException("Another account already uses this email.");
        }

        boolean demoting = user.getRole() == Role.ADMIN && request.role() != Role.ADMIN;
        if (demoting) {
            if (user.getEmail().equalsIgnoreCase(actorEmail)) {
                throw new ConflictException("You cannot change your own admin role.");
            }
            if (userRepository.countByRole(Role.ADMIN) <= 1) {
                throw new ConflictException("At least one admin must remain.");
            }
        }

        if (user.getRole() == Role.STUDENT && request.role() == Role.STUDENT) {
            String rollNumber = request.rollNumber().trim();
            Student student = studentRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student record not found."));
            if (hasFeeRecords(student.getStudentId())) {
                throw new ConflictException("This student has fee records and needs an admin to move them first.");
            }
            student.updateRollNumber(rollNumber);
            studentRepository.save(student);
        }

        user.update(email, request.firstName().trim(), request.lastName().trim(), request.role());
        return toUserResponse(user);
    }

    @Transactional
    public void deleteUser(Long userId, String actorEmail) {
        User user = findUser(userId);

        if (user.getRole() == Role.ADMIN) {
            if (user.getEmail().equalsIgnoreCase(actorEmail)) {
                throw new ConflictException("You cannot delete your own account.");
            }
            if (userRepository.countByRole(Role.ADMIN) <= 1) {
                throw new ConflictException("At least one admin must remain.");
            }
            adminRepository.deleteByAdminId(userId);
        } else {
            if (paymentRepository.existsByStudentStudentId(userId)) {
                throw new ConflictException("This student has recorded payments. Void the payments before deleting the account.");
            }
            if (assignmentRepository.existsByStudentStudentId(userId)) {
                throw new ConflictException("This student still has assigned bills. Remove the assignments before deleting the account.");
            }
            studentRepository.deleteById(userId);
        }

        userRepository.delete(user);
    }


    private boolean hasFeeRecords(Long studentId) {
        return paymentRepository.existsByStudentStudentId(studentId)
            || assignmentRepository.existsByStudentStudentId(studentId);
    }
    @Transactional(readOnly = true)
    public Page<AdminBillResponse> listBills(Pageable pageable) {
        return billRepository.findAllByOrderByBillIdDesc(pageable)
            .map(this::toBillResponse);
    }

    @Transactional
    public AdminBillResponse createBill(CreateBillRequest request, String actorEmail) {
        if (request.deadline().isBefore(request.billDate())) {
            throw new BadRequestException("Deadline cannot be before the bill date.");
        }

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        Admin creator = userRepository.findByEmailIgnoreCase(actorEmail)
            .flatMap(user -> adminRepository.findById(user.getUserId()))
            .orElseThrow(() -> new ResourceNotFoundException("Only an admin can raise a bill."));
        Bill bill = billRepository.save(new Bill(
            request.description().trim(),
            amount,
            request.billDate(),
            request.deadline(),
            creator
        ));

        assignStudents(bill, request.studentIds());
        return toBillResponse(bill);
    }

    @Transactional
    public AdminBillResponse updateBill(Long billId, UpdateBillRequest request) {
        Bill bill = findBill(billId);

        if (request.deadline().isBefore(request.billDate())) {
            throw new BadRequestException("Deadline cannot be before the bill date.");
        }

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal collected = paymentRepository.sumPaidAmountForBill(billId).setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(collected) < 0) {
            throw new ConflictException(
                "The bill amount cannot be lower than the " + collected + " already collected against it."
            );
        }

        bill.update(request.description().trim(), amount, request.billDate(), request.deadline());
        return toBillResponse(bill);
    }

    @Transactional
    public void deleteBill(Long billId) {
        Bill bill = findBill(billId);

        if (paymentRepository.existsByBillBillId(billId)) {
            throw new ConflictException("This bill has recorded payments. Void the payments before deleting the bill.");
        }

        assignmentRepository.deleteByBillBillId(billId);
        billRepository.delete(bill);
    }

    @Transactional
    public AdminBillResponse assignBill(Long billId, AssignBillRequest request) {
        Bill bill = findBill(billId);
        assignStudents(bill, request.studentIds());
        return toBillResponse(bill);
    }

    @Transactional
    public AdminBillResponse unassignBill(Long billId, Long studentId) {
        Bill bill = findBill(billId);
        BillAssignment assignment = assignmentRepository
            .findByStudentStudentIdAndBillBillId(studentId, billId)
            .orElseThrow(() -> new ResourceNotFoundException("This student is not assigned to this bill."));

        if (paymentRepository.existsByStudentStudentIdAndBillBillId(studentId, billId)) {
            throw new ConflictException("This student has paid towards the bill. Void the payments before removing the assignment.");
        }

        assignmentRepository.delete(assignment);
        return toBillResponse(bill);
    }

    @Transactional(readOnly = true)
    public Page<AdminPaymentResponse> listPayments(Pageable pageable) {
        return paymentRepository.findAllByOrderByPaymentDateDesc(pageable)
            .map(this::toPaymentResponse);
    }

    @Transactional
    public AdminPaymentResponse updatePayment(Long paymentId, UpdatePaymentRequest request) {
        StudentPayment payment = findPayment(paymentId);
        String description = StringUtils.hasText(request.description())
            ? request.description().trim()
            : null;

        payment.correct(request.paymentDate(), description);
        return toPaymentResponse(payment);
    }

    @Transactional
    public void deletePayment(Long paymentId) {
        paymentRepository.delete(findPayment(paymentId));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
    }

    private Bill findBill(Long billId) {
        return billRepository.findById(billId)
            .orElseThrow(() -> new ResourceNotFoundException("Bill not found."));
    }

    private StudentPayment findPayment(Long paymentId) {
        return paymentRepository.findById(paymentId)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found."));
    }

    private void assignStudents(Bill bill, List<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return;
        }

        Set<Long> uniqueIds = new LinkedHashSet<>(studentIds);
        List<Student> students = studentRepository.findAllById(uniqueIds);
        if (students.size() != uniqueIds.size()) {
            throw new ResourceNotFoundException("One or more selected students were not found.");
        }

        for (Student student : students) {
            if (!assignmentRepository.existsByStudentStudentIdAndBillBillId(
                student.getStudentId(),
                bill.getBillId()
            )) {
                assignmentRepository.save(new BillAssignment(student, bill));
            }
        }
    }

    private UserResponse toUserResponse(User user) {
        if (user.getRole() == Role.ADMIN) {
            return new UserResponse(user.getUserId(), null, user.getFirstName(), user.getLastName(),
                user.getEmail(), user.getRole());
        }
        String rollNumber = studentRepository.findById(user.getUserId())
            .map(Student::getRollNumber)
            .orElse(null);
        return new UserResponse(user.getUserId(), rollNumber, user.getFirstName(), user.getLastName(),
            user.getEmail(), user.getRole());
    }

    private AdminBillResponse toBillResponse(Bill bill) {
        return new AdminBillResponse(
            bill.getBillId(),
            bill.getDescription(),
            bill.getAmount(),
            bill.getBillDate(),
            bill.getDeadline(),
            assignmentRepository.countByBillBillId(bill.getBillId()),
            bill.getCreatedBy().getUser().getFullName()
        );
    }

    private AdminPaymentResponse toPaymentResponse(StudentPayment payment) {
        return new AdminPaymentResponse(
            payment.getPaymentId(),
            payment.getStudent().getFullName(),
            payment.getStudent().getRollNumber(),
            payment.getBill().getDescription(),
            payment.getAmount(),
            payment.getPaymentDate(),
            payment.getDescription(),
            payment.isEdited()
        );
    }
}
