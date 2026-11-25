package com.iiitb.cse513b.project.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StudentBillResponse(
    Long studentBillId,
    String description,
    BigDecimal amount,
    BigDecimal paidAmount,
    BigDecimal outstandingAmount,
    boolean overdue,
    LocalDate deadline
) {
}
