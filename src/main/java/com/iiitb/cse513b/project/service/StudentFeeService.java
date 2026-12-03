package com.iiitb.cse513b.project.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.iiitb.cse513b.project.entity.BillAssignment;
import com.iiitb.cse513b.project.repository.BillAssignmentRepository;

import com.iiitb.cse513b.project.common.exception.BadRequestException;
import com.iiitb.cse513b.project.common.exception.ConflictException;
import com.iiitb.cse513b.project.common.exception.ResourceNotFoundException;
import com.iiitb.cse513b.project.dto.PaymentRequest;
import com.iiitb.cse513b.project.dto.PaymentResponse;
import com.iiitb.cse513b.project.dto.StudentBillResponse;
import com.iiitb.cse513b.project.entity.StudentPayment;
import com.iiitb.cse513b.project.repository.StudentPaymentRepository;

@Service
public class StudentFeeService {

    private final BillAssignmentRepository assignmentRepository;
    private final StudentPaymentRepository paymentRepository;

    public StudentFeeService(BillAssignmentRepository assignmentRepository, StudentPaymentRepository paymentRepository) {
        this.assignmentRepository = assignmentRepository;
        this.paymentRepository = paymentRepository;
    }

    /**
     * Bills that the student still has to pay or has partly paid, paged at the
     * database. A settled bill is skipped, so a page may hold fewer than size rows.
     */
    @Transactional(readOnly = true)
    public Page<StudentBillResponse> listBills(Long studentId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<StudentBillResponse> result = assignmentRepository
            .findByStudentStudentIdOrderByAssignmentIdAsc(studentId, pageable)
            .map(this::toResponse);

        List<StudentBillResponse> due = new ArrayList<>();
        for (StudentBillResponse bill : result.getContent()) {
            if (bill.outstandingAmount().signum() > 0) {
                due.add(bill);
            }
        }
        return new PageImpl<>(due, pageable, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listPayments(Long studentId) {
        return paymentRepository.findByStudentStudentIdOrderByPaymentDateDesc(studentId)
            .stream()
            .map(this::toPaymentResponse)
            .toList();
    }

    @Transactional
    public PaymentResponse pay(Long studentId, PaymentRequest request) {
        BillAssignment studentBill = assignmentRepository
            .findByAssignmentIdAndStudentStudentId(request.studentBillId(), studentId)
            .orElseThrow(() -> new ResourceNotFoundException("Bill not found for this student."));

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal outstanding = outstanding(studentBill);
        if (outstanding.signum() == 0) {
            throw new ConflictException("This bill is already settled.");
        }
        if (amount.compareTo(outstanding) > 0) {
            throw new BadRequestException("Payment cannot exceed the outstanding amount of " + outstanding + ".");
        }

        String description = StringUtils.hasText(request.description())
            ? request.description().trim()
            : "Fee instalment";

        return toPaymentResponse(paymentRepository.save(new StudentPayment(
            studentBill.getStudent(),
            studentBill.getBill(),
            amount,
            LocalDateTime.now(),
            description
        )));
    }

    private StudentBillResponse toResponse(BillAssignment studentBill) {
        BigDecimal total = studentBill.getBill().getAmount();
        BigDecimal outstanding = outstanding(studentBill);
        return new StudentBillResponse(
            studentBill.getAssignmentId(),
            studentBill.getBill().getDescription(),
            total,
            total.subtract(outstanding),
            outstanding,
            studentBill.getBill().getDeadline().isBefore(LocalDate.now()),
            studentBill.getBill().getDeadline()
        );
    }

    private BigDecimal outstanding(BillAssignment studentBill) {
        BigDecimal paid = paymentRepository.sumPaidAmount(
            studentBill.getStudent().getStudentId(),
            studentBill.getBill().getBillId()
        );
        BigDecimal outstanding = studentBill.getBill().getAmount().subtract(paid);
        return outstanding.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private PaymentResponse toPaymentResponse(StudentPayment payment) {
        return new PaymentResponse(
            payment.getPaymentId(),
            payment.getBill().getDescription(),
            payment.getAmount(),
            payment.getPaymentDate(),
            payment.getDescription()
        );
    }
}
