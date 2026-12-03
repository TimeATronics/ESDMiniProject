package com.iiitb.cse513b.project.entity;

import com.iiitb.cse513b.project.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Student profile for a user. Shares the user id as student_id, so the profile
 * joins straight back to the login identity.
 */
@Entity
@Table(name = "students")
public class Student {

    @Id
    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "roll_number", nullable = false, unique = true, length = 20)
    private String rollNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "student_id", nullable = false)
    private User user;

    protected Student() {
    }

    public Student(User user, String rollNumber) {
        this.rollNumber = rollNumber;
        this.user = user;
    }

    public void updateRollNumber(String rollNumber) {
        this.rollNumber = rollNumber;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getRollNumber() {
        return rollNumber;
    }

    public User getUser() {
        return user;
    }

    public String getEmail() {
        return user.getEmail();
    }

    public String getFullName() {
        return user.getFullName();
    }
}
