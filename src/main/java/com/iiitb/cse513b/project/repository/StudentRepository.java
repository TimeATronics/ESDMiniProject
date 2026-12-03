package com.iiitb.cse513b.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.iiitb.cse513b.project.entity.Student;

public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsByRollNumberIgnoreCase(String rollNumber);
}
