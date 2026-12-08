package com.iiitb.cse513b.project.entity;

import com.iiitb.cse513b.project.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Admin profile for a user. Shares the user id as its own id, so the admin row
 * joins straight back to the login identity.
 */
@Entity
@Table(name = "Employees")
public class Admin {

    @Id
    @Column(name = "admin_id")
    private Long adminId;

    @Column(name = "employee_code", nullable = false, unique = true, length = 20)
    private String employeeCode;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "admin_id", nullable = false)
    private User user;

    protected Admin() {
    }

    public Admin(User user) {
        this.user = user;
    }

    @PrePersist
    void assignEmployeeCode() {
        if (employeeCode == null) {
            employeeCode = "ADMIN" + adminId;
        }
    }

    public Long getAdminId() {
        return adminId;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public User getUser() {
        return user;
    }
}
