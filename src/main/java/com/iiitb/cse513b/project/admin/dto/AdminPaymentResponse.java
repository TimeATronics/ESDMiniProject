package com.iiitb.cse513b.project.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminPaymentResponse(
    Long paymentId,
    String studentName,
    String rollNumber,
    String billDescription,
    BigDecimal amount,
    LocalDateTime paymentDate,
    String description,
    boolean edited
) {
}
