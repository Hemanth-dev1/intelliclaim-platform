package com.intelliclaim.notification.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Consumed from the {@code application-submitted} Kafka topic.
 * Must match the structure published by the Application Service.
 */
public class ApplicationSubmittedEvent {

    private Long applicationId;
    private Long customerId;
    private BigDecimal loanAmount;
    private String loanType;
    private Instant timestamp;

    public ApplicationSubmittedEvent() {}

    // --- Getters & Setters ---

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public BigDecimal getLoanAmount() { return loanAmount; }
    public void setLoanAmount(BigDecimal loanAmount) { this.loanAmount = loanAmount; }

    public String getLoanType() { return loanType; }
    public void setLoanType(String loanType) { this.loanType = loanType; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
