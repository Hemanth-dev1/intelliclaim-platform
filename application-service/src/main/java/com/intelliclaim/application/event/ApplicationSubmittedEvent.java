package com.intelliclaim.application.event;

import com.intelliclaim.application.model.LoanType;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Event published to Kafka when a customer submits a new loan application.
 */
public class ApplicationSubmittedEvent {

    private Long applicationId;
    private Long customerId;
    private BigDecimal loanAmount;
    private LoanType loanType;
    private Instant timestamp;

    public ApplicationSubmittedEvent() {}

    public ApplicationSubmittedEvent(Long applicationId, Long customerId,
                                     BigDecimal loanAmount, LoanType loanType) {
        this.applicationId = applicationId;
        this.customerId = customerId;
        this.loanAmount = loanAmount;
        this.loanType = loanType;
        this.timestamp = Instant.now();
    }

    // --- Getters & Setters ---

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public BigDecimal getLoanAmount() { return loanAmount; }
    public void setLoanAmount(BigDecimal loanAmount) { this.loanAmount = loanAmount; }

    public LoanType getLoanType() { return loanType; }
    public void setLoanType(LoanType loanType) { this.loanType = loanType; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
