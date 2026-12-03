package com.iiitb.cse513b.project.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.iiitb.cse513b.project.entity.StudentPayment;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentPaymentRepository extends JpaRepository<StudentPayment, Long> {

    @EntityGraph(attributePaths = {"bill"})
    List<StudentPayment> findByStudentStudentIdOrderByPaymentDateDesc(Long studentId);

    @EntityGraph(attributePaths = {"bill"})
    List<StudentPayment> findByStudentStudentIdAndBillBillIdOrderByPaymentDateDesc(Long studentId, Long billId);

    @Query("""
        select coalesce(sum(p.amount), 0)
        from StudentPayment p
        where p.student.studentId = :studentId
          and p.bill.billId = :billId
        """)
    BigDecimal sumPaidAmount(@Param("studentId") Long studentId, @Param("billId") Long billId);

    @Query("""
        select coalesce(sum(p.amount), 0)
        from StudentPayment p
        where p.bill.billId = :billId
        """)
    BigDecimal sumPaidAmountForBill(@Param("billId") Long billId);

    boolean existsByStudentStudentId(Long studentId);

    boolean existsByBillBillId(Long billId);

    boolean existsByStudentStudentIdAndBillBillId(Long studentId, Long billId);

    @EntityGraph(attributePaths = {"student", "bill"})
    Page<StudentPayment> findAllByOrderByPaymentDateDesc(Pageable pageable);
}
