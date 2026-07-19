package com.intelliclaim.ai.event;

import com.intelliclaim.ai.model.RiskLevel;

import java.time.Instant;

/**
 * Published to the {@code risk-assessment-completed} Kafka topic after
 * the LLM has finished generating a risk assessment for a loan application.
 */
public class RiskAssessmentCompletedEvent {

    private Long applicationId;
    private String riskNarrative;
    private RiskLevel riskLevel;
    private int riskScore;
    private Instant timestamp;

    public RiskAssessmentCompletedEvent() {}

    public RiskAssessmentCompletedEvent(Long applicationId, String riskNarrative,
                                         RiskLevel riskLevel, int riskScore) {
        this.applicationId = applicationId;
        this.riskNarrative = riskNarrative;
        this.riskLevel = riskLevel;
        this.riskScore = riskScore;
        this.timestamp = Instant.now();
    }

    // --- Getters & Setters ---

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public String getRiskNarrative() { return riskNarrative; }
    public void setRiskNarrative(String riskNarrative) { this.riskNarrative = riskNarrative; }

    public RiskLevel getRiskLevel() { return riskLevel; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }

    public int getRiskScore() { return riskScore; }
    public void setRiskScore(int riskScore) { this.riskScore = riskScore; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
