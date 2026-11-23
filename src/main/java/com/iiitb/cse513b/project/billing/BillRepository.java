package com.iiitb.cse513b.project.billing;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillRepository extends JpaRepository<Bill, Long> {

    Page<Bill> findAllByOrderByBillIdDesc(Pageable pageable);
}
