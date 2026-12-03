package com.iiitb.cse513b.project.repository;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.iiitb.cse513b.project.entity.Bill;

public interface BillRepository extends JpaRepository<Bill, Long> {

    Page<Bill> findAllByOrderByBillIdDesc(Pageable pageable);
}
