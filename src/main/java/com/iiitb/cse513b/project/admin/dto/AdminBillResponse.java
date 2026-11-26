package com.iiitb.cse513b.project.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AdminBillResponse(
    Long billId,
    String description,
    BigDecimal amount,
    LocalDate billDate,
    LocalDate deadline,
    long assignedStudentCount,
    String createdBy
) {
}
