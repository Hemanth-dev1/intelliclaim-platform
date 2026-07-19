package com.intelliclaim.application.dto;

import com.intelliclaim.application.model.LoanApplication;
import com.intelliclaim.application.model.LoanStatus;
import com.intelliclaim.application.model.LoanType;

import java.math.BigDecimal;
import java.time.Instant;

public class ApplicationResponse {

    private Long id;
    private Long customerId;
    private String applicantName;
    private BigDecimal loanAmount;
    private LoanType loanType;
    private LoanStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    public ApplicationResponse() {}

    public static ApplicationResponse from(LoanApplication entity) {
        var dto = new ApplicationResponse();
        dto.setId(entity.getId());
        dto.setCustomerId(entity.getCustomerId());
        dto.setApplicantName(entity.getApplicantName());
        dto.setLoanAmount(entity.getLoanAmount());
        dto.setLoanType(entity.getLoanType());
        dto.setStatus(entity.getStatus());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }

    // --- Getters & Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getApplicantName() { return applicantName; }
    public void setApplicantName(String applicantName) { this.applicantName = applicantName; }

    public BigDecimal getLoanAmount() { return loanAmount; }
    public void setLoanAmount(BigDecimal loanAmount) { this.loanAmount = loanAmount; }

    public LoanType getLoanType() { return loanType; }
    public void setLoanType(LoanType loanType) { this.loanType = loanType; }

    public LoanStatus getStatus() { return status; }
    public void setStatus(LoanStatus status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
