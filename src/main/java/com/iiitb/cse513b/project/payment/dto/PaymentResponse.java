package com.iiitb.cse513b.project.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
    Long paymentId,
    String billDescription,
    BigDecimal amount,
    LocalDateTime paymentDate,
    String description
) {
}
