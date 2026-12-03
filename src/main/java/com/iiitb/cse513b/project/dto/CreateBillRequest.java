package com.iiitb.cse513b.project.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.iiitb.cse513b.project.entity.Bill;

public record CreateBillRequest(
    @NotBlank(message = "Description is required.")
    @Size(max = 255, message = "Description must be at most 255 characters.")
    String description,

    @NotNull(message = "Amount is required.")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero.")
    @Digits(integer = 10, fraction = 2, message = "Amount must have at most two decimal places.")
    BigDecimal amount,

    @NotNull(message = "Bill date is required.")
    LocalDate billDate,

    @NotNull(message = "Deadline is required.")
    LocalDate deadline,

    List<Long> studentIds
) {
    public CreateBillRequest {
        studentIds = studentIds == null ? List.of() : List.copyOf(studentIds);
    }
}
