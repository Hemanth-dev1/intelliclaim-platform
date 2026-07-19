package com.intelliclaim.ai.dto;

/**
 * Structured output POJO that the LLM is instructed to populate.
 * Spring AI's {@code ChatClient.entity()} deserializes the model's
 * JSON response into this class for type-safe extraction.
 */
public class RiskAssessmentRanking {

    /** LOW, MEDIUM, or HIGH. */
    private String riskLevel;

    /** A short paragraph explaining the risk assessment. */
    private String riskNarrative;

    /** Numeric risk score from 0 (safe) to 100 (very risky). */
    private int riskScore;

    // --- Getters & Setters ---

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getRiskNarrative() { return riskNarrative; }
    public void setRiskNarrative(String riskNarrative) { this.riskNarrative = riskNarrative; }

    public int getRiskScore() { return riskScore; }
    public void setRiskScore(int riskScore) { this.riskScore = riskScore; }
}
