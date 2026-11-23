package com.iiitb.cse513b.project.billing;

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
import jakarta.persistence.UniqueConstraint;

/**
 * Links a bill to a student it applies to. One row per applied student.
 */
@Entity
@Table(
    name = "bill_assignments",
    uniqueConstraints = @UniqueConstraint(name = "uq_bill_assignments", columnNames = {"student_id", "bill_id"})
)
public class BillAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id")
    private Long assignmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bill_id", nullable = false)
    private Bill bill;

    protected BillAssignment() {
    }

    public BillAssignment(Student student, Bill bill) {
        this.student = student;
        this.bill = bill;
    }

    public Long getAssignmentId() {
        return assignmentId;
    }

    public Student getStudent() {
        return student;
    }

    public Bill getBill() {
        return bill;
    }
}
