package com.iiitb.cse513b.project.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.iiitb.cse513b.project.billing.Bill;
import com.iiitb.cse513b.project.student.Student;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "student_payments")
public class StudentPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    private Long paymentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bill_id", nullable = false)
    private Bill bill;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "payment_date", nullable = false)
    private LocalDateTime paymentDate;

    @Column(name = "edited", nullable = false)
    private boolean edited;

    protected StudentPayment() {
    }

    public StudentPayment(Student student, Bill bill, BigDecimal amount, LocalDateTime paymentDate, String description) {
        this.student = student;
        this.bill = bill;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.description = description;
    }

    /**
     * The amount is never changed after a payment is recorded. A wrong amount is
     * voided and recorded again, so the ledger always reflects what the student paid.
     */
    public void correct(LocalDateTime paymentDate, String description) {
        this.paymentDate = paymentDate;
        this.description = description;
        this.edited = true;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public Student getStudent() {
        return student;
    }

    public Bill getBill() {
        return bill;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public boolean isEdited() {
        return edited;
    }
}
