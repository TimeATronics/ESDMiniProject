package com.iiitb.cse513b.project.admin.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;

public record AssignBillRequest(
    @NotEmpty(message = "Select at least one student.")
    List<Long> studentIds
) {
}
