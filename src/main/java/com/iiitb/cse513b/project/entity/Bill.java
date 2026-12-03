package com.iiitb.cse513b.project.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.iiitb.cse513b.project.entity.Admin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A fee bill. The admin who raised it is recorded; the students it applies to
 * are linked through the assignment table.
 */
@Entity
@Table(name = "bills")
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bill_id")
    private Long billId;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "bill_date", nullable = false)
    private LocalDate billDate;

    @Column(name = "deadline", nullable = false)
    private LocalDate deadline;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private Admin createdBy;

    protected Bill() {
    }

    public Bill(String description, BigDecimal amount, LocalDate billDate, LocalDate deadline, Admin createdBy) {
        this.description = description;
        this.amount = amount;
        this.billDate = billDate;
        this.deadline = deadline;
        this.createdBy = createdBy;
    }

    public void update(String description, BigDecimal amount, LocalDate billDate, LocalDate deadline) {
        this.description = description;
        this.amount = amount;
        this.billDate = billDate;
        this.deadline = deadline;
    }

    public Long getBillId() {
        return billId;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getBillDate() {
        return billDate;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public Admin getCreatedBy() {
        return createdBy;
    }
}
