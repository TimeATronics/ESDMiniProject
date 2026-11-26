package com.iiitb.cse513b.project.admin.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Only the date and note can be corrected. The amount is fixed once recorded;
 * a wrong amount is voided and entered again.
 */
public record UpdatePaymentRequest(
    @NotNull(message = "Payment date is required.")
    LocalDateTime paymentDate,

    @Size(max = 255, message = "Description must be at most 255 characters.")
    String description
) {
}
