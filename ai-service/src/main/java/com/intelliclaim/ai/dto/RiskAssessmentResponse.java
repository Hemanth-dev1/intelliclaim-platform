package com.intelliclaim.ai.dto;

import com.intelliclaim.ai.model.RiskAssessment;
import com.intelliclaim.ai.model.RiskLevel;

import java.time.Instant;

public class RiskAssessmentResponse {

    private Long id;
    private Long applicationId;
    private String riskNarrative;
    private RiskLevel riskLevel;
    private int riskScore;
    private Instant createdAt;

    public RiskAssessmentResponse() {}

    public static RiskAssessmentResponse from(RiskAssessment entity) {
        var dto = new RiskAssessmentResponse();
        dto.setId(entity.getId());
        dto.setApplicationId(entity.getApplicationId());
        dto.setRiskNarrative(entity.getRiskNarrative());
        dto.setRiskLevel(entity.getRiskLevel());
        dto.setRiskScore(entity.getRiskScore());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    // --- Getters & Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public String getRiskNarrative() { return riskNarrative; }
    public void setRiskNarrative(String riskNarrative) { this.riskNarrative = riskNarrative; }

    public RiskLevel getRiskLevel() { return riskLevel; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }

    public int getRiskScore() { return riskScore; }
    public void setRiskScore(int riskScore) { this.riskScore = riskScore; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
