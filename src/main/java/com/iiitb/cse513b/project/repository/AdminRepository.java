package com.iiitb.cse513b.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.iiitb.cse513b.project.entity.Admin;

public interface AdminRepository extends JpaRepository<Admin, Long> {

    void deleteByAdminId(Long adminId);
}
