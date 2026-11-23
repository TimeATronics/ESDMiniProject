package com.iiitb.cse513b.project.admin;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminRepository extends JpaRepository<Admin, Long> {

    void deleteByAdminId(Long adminId);
}
