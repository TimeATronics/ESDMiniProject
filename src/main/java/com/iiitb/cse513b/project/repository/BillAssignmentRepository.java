package com.iiitb.cse513b.project.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.iiitb.cse513b.project.entity.BillAssignment;
import org.springframework.data.jpa.repository.Modifying;

public interface BillAssignmentRepository extends JpaRepository<BillAssignment, Long> {

    @EntityGraph(attributePaths = "bill")
    Page<BillAssignment> findByStudentStudentIdOrderByAssignmentIdAsc(Long studentId, Pageable pageable);

    @EntityGraph(attributePaths = "bill")
    Optional<BillAssignment> findByAssignmentIdAndStudentStudentId(Long assignmentId, Long studentId);

    @EntityGraph(attributePaths = "bill")
    Optional<BillAssignment> findByStudentStudentIdAndBillBillId(Long studentId, Long billId);

    boolean existsByStudentStudentIdAndBillBillId(Long studentId, Long billId);

    boolean existsByStudentStudentId(Long studentId);

    long countByBillBillId(Long billId);

    @Modifying
    void deleteByBillBillId(Long billId);
}
