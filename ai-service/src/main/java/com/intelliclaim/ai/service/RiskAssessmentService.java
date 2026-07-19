package com.intelliclaim.ai.service;

import com.intelliclaim.ai.dto.RiskAssessmentRanking;
import com.intelliclaim.ai.dto.RiskAssessmentResponse;
import com.intelliclaim.ai.event.ApplicationSubmittedEvent;
import com.intelliclaim.ai.event.RiskAssessmentCompletedEvent;
import com.intelliclaim.ai.model.RiskAssessment;
import com.intelliclaim.ai.model.RiskLevel;
import com.intelliclaim.ai.repository.RiskAssessmentRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Core service that consumes {@link ApplicationSubmittedEvent}s,
 * calls the LLM to generate a risk narrative, persists the result,
 * and publishes a {@link RiskAssessmentCompletedEvent}.
 */
@Service
public class RiskAssessmentService {

    private static final Logger log = LoggerFactory.getLogger(RiskAssessmentService.class);

    private final ChatClient riskAssessmentChatClient;
    private final RiskAssessmentRepository repository;
    private final RiskAssessmentEventPublisher eventPublisher;

    public RiskAssessmentService(ChatClient riskAssessmentChatClient,
                                  RiskAssessmentRepository repository,
                                  RiskAssessmentEventPublisher eventPublisher) {
        this.riskAssessmentChatClient = riskAssessmentChatClient;
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Process an incoming application submission: call the LLM, persist the
     * assessment, and publish the completion event.
     */
    @Transactional
    public void processApplication(ApplicationSubmittedEvent event) {
        Long applicationId = event.getApplicationId();

        // Idempotency check — skip if already assessed
        if (repository.existsByApplicationId(applicationId)) {
            log.info("Risk assessment already exists for application #{}, skipping", applicationId);
            return;
        }

        log.info("Processing risk assessment for application #{} ({}, ${})",
                applicationId, event.getLoanType(), event.getLoanAmount());

        try {
            // Build the prompt and call the LLM
            RiskAssessmentRanking ranking = callLlm(event);

            // Map the LLM response to our domain
            RiskLevel riskLevel = parseRiskLevel(ranking.getRiskLevel());
            int riskScore = clampScore(ranking.getRiskScore());
            String narrative = ranking.getRiskNarrative() != null
                    ? ranking.getRiskNarrative()
                    : "No narrative provided.";

            // Persist
            var assessment = new RiskAssessment(applicationId, narrative, riskLevel, riskScore);
            assessment = repository.save(assessment);

            log.info("Risk assessment saved for application #{}: level={}, score={}",
                    applicationId, riskLevel, riskScore);

            // Publish completion event
            eventPublisher.publishRiskAssessmentCompleted(
                    new RiskAssessmentCompletedEvent(applicationId, narrative, riskLevel, riskScore));

        } catch (Exception e) {
            log.error("Failed to generate risk assessment for application #{}: {}",
                    applicationId, e.getMessage(), e);
            // In production, you'd send this to a dead-letter topic or retry queue
        }
    }

    /**
     * Fetch the risk assessment for a given application.
     */
    public RiskAssessmentResponse getByApplicationId(Long applicationId) {
        var assessment = repository.findByApplicationId(applicationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Risk assessment not found for application: " + applicationId));
        return RiskAssessmentResponse.from(assessment);
    }

    // ---------- Private helpers ----------

    /**
     * Build the prompt and call the LLM, requesting structured JSON output.
     * <p>
     * Protected by a {{@link CircuitBreaker}} — if the LLM is unreachable,
     * slow, or returning errors, the circuit opens and {@code fallbackRanking}
     * returns a safe default assessment.
     */
    @CircuitBreaker(name = "llmRiskAssessmentCircuitBreaker", fallbackMethod = "fallbackRanking")
    RiskAssessmentRanking callLlm(ApplicationSubmittedEvent event) {
        String prompt = buildPrompt(
                event.getLoanAmount(),
                event.getLoanType(),
                event.getCustomerId()
        );

        // Use Spring AI's ChatClient with structured output via .entity()
        return riskAssessmentChatClient.prompt()
                .user(prompt)
                .call()
                .entity(RiskAssessmentRanking.class);
    }

    /**
     * Fallback when the circuit is open or the LLM call throws an exception.
     * Returns a safe default assessment so the pipeline can continue.
     */
    @SuppressWarnings("unused")
    RiskAssessmentRanking fallbackRanking(ApplicationSubmittedEvent event, Throwable t) {
        log.warn("Circuit breaker triggered for LLM risk assessment (application #{}): {}",
                event.getApplicationId(), t.getMessage());

        RiskAssessmentRanking fallback = new RiskAssessmentRanking();
        fallback.setRiskLevel("MEDIUM");
        fallback.setRiskNarrative(
                "Risk assessment pending — manual review required. " +
                "The automated analysis service is currently unavailable."
        );
        fallback.setRiskScore(50);
        return fallback;
    }

    /**
     * Build a detailed prompt for the LLM.
     */
    private String buildPrompt(BigDecimal loanAmount, String loanType, Long customerId) {
        return String.format("""
                Analyze the following loan application and provide a risk assessment.
                
                LOAN DETAILS:
                - Amount: $%s
                - Type: %s
                - Customer ID: %d (placeholder — no credit history available)
                
                CUSTOMER RISK PROFILE (PLACEHOLDER):
                - Credit Score: Not available (new customer)
                - Debt-to-Income Ratio: Not available
                - Employment Status: Not verified
                - Existing Accounts: None with IntelliClaim
                
                INSTRUCTIONS:
                1. Assess the risk of this loan application given the limited information.
                2. Consider general market factors for the loan type.
                3. Provide a risk narrative (2-4 sentences) explaining your reasoning.
                4. Classify overall risk as LOW, MEDIUM, or HIGH.
                5. Provide a numeric risk score from 0 (safest) to 100 (riskiest).
                
                Respond with valid JSON matching this structure:
                {
                  "riskLevel": "LOW|MEDIUM|HIGH",
                  "riskNarrative": "your analysis here",
                  "riskScore": 0-100
                }
                """,
                loanAmount != null ? loanAmount.toPlainString() : "0.00",
                loanType != null ? loanType : "UNKNOWN",
                customerId != null ? customerId : 0L);
    }

    /**
     * Safely parse the risk level string from the LLM.
     */
    private RiskLevel parseRiskLevel(String level) {
        if (level == null) return RiskLevel.MEDIUM;
        try {
            return RiskLevel.valueOf(level.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            log.warn("Unknown risk level from LLM: '{}', defaulting to MEDIUM", level);
            return RiskLevel.MEDIUM;
        }
    }

    /**
     * Clamp the risk score to 0–100.
     */
    private int clampScore(int score) {
        return Math.max(0, Math.min(100, score));
    }
}
