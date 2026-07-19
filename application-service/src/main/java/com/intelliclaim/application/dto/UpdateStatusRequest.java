package com.intelliclaim.application.dto;

import com.intelliclaim.application.model.LoanStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateStatusRequest {

    @NotNull(message = "Status is required")
    private LoanStatus status;

    // --- Getters & Setters ---

    public LoanStatus getStatus() { return status; }
    public void setStatus(LoanStatus status) { this.status = status; }
}
