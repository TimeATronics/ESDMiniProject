package com.iiitb.cse513b.project.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.iiitb.cse513b.project.entity.Bill;

public record PaymentRequest(
    @NotNull(message = "Bill is required.")
    Long studentBillId,

    @NotNull(message = "Amount is required.")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero.")
    @Digits(integer = 10, fraction = 2, message = "Amount must have at most two decimal places.")
    BigDecimal amount,

    @Size(max = 255, message = "Description must be at most 255 characters.")
    String description
) {
}
