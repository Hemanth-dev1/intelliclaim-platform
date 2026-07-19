package com.intelliclaim.ai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Seeds the pgvector store with sample loan/insurance policy documents
 * on application startup (only if the store is empty).
 * <p>
 * These documents serve as the retrieval corpus for the RAG chatbot.
 */
@Component
public class PolicyDocumentSeeder {

    private static final Logger log = LoggerFactory.getLogger(PolicyDocumentSeeder.class);

    private final VectorStore vectorStore;

    public PolicyDocumentSeeder(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seed() {
        log.info("Checking whether policy documents need to be seeded…");

        // A simple check: if a similarity search on a broad term returns
        // nothing, the store is empty and we seed.
        List<Document> existing = vectorStore.similaritySearch("loan policy terms");
        if (!existing.isEmpty()) {
            log.info("Vector store already contains {} documents — skipping seed.", existing.size());
            return;
        }

        log.info("Seeding vector store with {} sample policy documents…", SAMPLE_POLICIES.size());

        List<Document> docs = SAMPLE_POLICIES.stream()
                .map(data -> new Document(data.text(), Map.of("source", data.source())))
                .toList();

        vectorStore.add(docs);
        log.info("Successfully seeded {} policy documents into pgvector.", docs.size());
    }

    // -----------------------------------------------------------------------
    // Sample policy records
    // -----------------------------------------------------------------------

    private record PolicyRecord(String source, String text) {}

    private static final List<PolicyRecord> SAMPLE_POLICIES = List.of(

            new PolicyRecord("Personal Loan Policy",
                    """
                    IntelliClaim Personal Loan Policy (v2026.1)
                    
                    LOAN AMOUNT LIMITS:
                    - Minimum personal loan: $1,000
                    - Maximum personal loan: $50,000
                    - Loans between $25,001 and $50,000 require a credit score of 680 or higher.
                    
                    INTEREST RATES:
                    - Standard APR: 8.99% – 24.99% based on credit tier.
                    - Customers with credit scores 720+ qualify for the preferred rate (8.99%–12.99%).
                    - First-time borrowers receive a 0.5% rate discount for the first 12 months.
                    
                    ELIGIBILITY:
                    - Minimum age: 21 years.
                    - Minimum annual income: $25,000.
                    - Must be a legal resident or citizen.
                    - Debt-to-income ratio must be below 45%.
                    
                    DOCUMENTATION:
                    - Government-issued photo ID required.
                    - Last 3 months of bank statements or pay stubs required.
                    - Credit check is mandatory for all applicants.
                    """),
            
            new PolicyRecord("Home Loan Policy",
                    """
                    IntelliClaim Home Loan Policy (v2026.1)
                    
                    LOAN TYPES:
                    - Fixed-rate mortgages: 15-year, 20-year, and 30-year terms available.
                    - Adjustable-rate mortgages (ARM): 5/1, 7/1, and 10/1 ARM options.
                    - FHA loans available for first-time homebuyers with down payments as low as 3.5%.
                    
                    DOWN PAYMENT REQUIREMENTS:
                    - Conventional loan minimum down payment: 5% (must have PMI if below 20%).
                    - FHA loan minimum down payment: 3.5% (requires MIP for life of loan).
                    - VA loans: 0% down payment for eligible veterans and active-duty military.
                    
                    MAXIMUM LOAN AMOUNTS:
                    - Conforming loan limit for 2026: $766,550 for single-family homes.
                    - High-cost areas: up to $1,149,825.
                    - Jumbo loans (above conforming limit): require 20% down and 720+ credit score.
                    
                    ELIGIBILITY:
                    - Self-employed borrowers must provide 2 years of tax returns.
                    - Property appraisal required for all loans.
                    - Homeowners insurance is mandatory; flood insurance required in flood zones.
                    """),
            
            new PolicyRecord("Auto Loan Policy",
                    """
                    IntelliClaim Auto Loan Policy (v2026.1)
                    
                    LOAN AMOUNT LIMITS:
                    - Minimum auto loan: $5,000
                    - Maximum auto loan: $100,000
                    - Loan-to-value ratio cannot exceed 110% (includes tax, title, and registration).
                    
                    TERMS:
                    - New vehicles: 36, 48, 60, or 72-month terms available.
                    - Used vehicles: 36, 48, or 60-month terms (must be model year 2018 or newer).
                    - Refinancing available for existing auto loans with 12+ months remaining.
                    
                    INTEREST RATES:
                    - New vehicle starting APR: 5.49% (720+ credit score).
                    - Used vehicle starting APR: 6.99% (720+ credit score).
                    - Electric/hybrid vehicles receive a 0.25% rate discount.
                    
                    ELIGIBILITY:
                    - Vehicle must be titled in the applicant's name.
                    - Full coverage insurance required for the loan term.
                    - No open auto loan defaults on credit report.
                    """),
            
            new PolicyRecord("Insurance Claim Processing",
                    """
                    IntelliClaim Insurance Claim Processing Guidelines (v2026.1)
                    
                    CLAIM TYPES:
                    - Auto insurance claims: collision, comprehensive, liability.
                    - Homeowners insurance claims: property damage, theft, liability.
                    - Health insurance claims: medical procedures, prescriptions, preventive care.
                    
                    PROCESSING TIMELINES:
                    - Auto claims: initial review within 48 hours; settlement within 10 business days.
                    - Homeowners claims: adjuster dispatched within 24 hours; settlement within 30 days.
                    - Health claims: processed within 15 business days of receipt.
                    
                    REQUIRED DOCUMENTATION:
                    - Police report for theft and collision auto claims.
                    - Photographs of damage for property claims.
                    - Itemised receipts for health insurance claims.
                    - Signed claim form with policy number and date of incident.
                    
                    SETTLEMENT:
                    - Payments are issued via direct deposit or posted mail within 5 business days of approval.
                    - Policyholders may appeal denied claims within 60 days of the decision.
                    - Appeals are reviewed by a senior adjuster within 15 business days.
                    """),
            
            new PolicyRecord("Underwriting Guidelines",
                    """
                    IntelliClaim Underwriting Guidelines (v2026.1)
                    
                    RISK ASSESSMENT:
                    - Applications are classified as LOW, MEDIUM, or HIGH risk.
                    - LOW risk: credit score 720+, DTI below 30%, stable employment 2+ years.
                    - MEDIUM risk: credit score 620-719, DTI 30-44%, stable employment 1+ years.
                    - HIGH risk: credit score below 620, DTI 45%+, or employment gaps in the past year.
                    
                    APPROVAL AUTHORITY:
                    - AGENT role can approve LOW-risk applications up to $25,000.
                    - UNDERWRITER role can approve LOW and MEDIUM-risk applications up to $100,000.
                    - ADMIN role can approve any application regardless of risk level or amount.
                    - Applications flagged as HIGH risk require a manual review by a senior underwriter.
                    
                    REQUIRED VERIFICATION:
                    - Income verification via tax returns or pay stubs is mandatory.
                    - Employment verification via employer contact or third-party service.
                    - Identity verification via government-issued ID.
                    - For loans above $50,000: additional asset documentation required.
                    """),
            
            new PolicyRecord("Customer Service & Dispute Resolution",
                    """
                    IntelliClaim Customer Service & Dispute Resolution Policy (v2026.1)
                    
                    CUSTOMER SUPPORT:
                    - Phone support: Monday–Friday, 8 AM – 8 PM EST.
                    - Online chat: 24/7 through the customer portal.
                    - Email responses within 24 business hours.
                    
                    DISPUTE PROCESS:
                    - Step 1: File a formal complaint through the customer portal or by calling support.
                    - Step 2: An agent reviews the complaint and provides an initial response within 5 business days.
                    - Step 3: If unresolved, the complaint escalates to a supervisor within 10 business days.
                    - Step 4: Final escalation to the ombudsman, with a decision within 30 business days.
                    
                    REFUNDS AND CANCELLATIONS:
                    - Loan applications can be cancelled within 3 business days without penalty (right of rescission).
                    - Insurance policies have a 30-day free look period for full refund on cancellation.
                    - Early payoff of loans has no prepayment penalty.
                    """)
    );
}
