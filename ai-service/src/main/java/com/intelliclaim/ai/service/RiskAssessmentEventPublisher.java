package com.intelliclaim.ai.service;

import com.intelliclaim.ai.event.RiskAssessmentCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Publishes {@code risk-assessment-completed} events to Kafka after
 * the LLM has finished processing a loan application.
 */
@Service
public class RiskAssessmentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RiskAssessmentEventPublisher.class);

    private static final String TOPIC_RISK_ASSESSMENT_COMPLETED = "risk-assessment-completed";

    private final KafkaTemplate<String, RiskAssessmentCompletedEvent> kafkaTemplate;

    public RiskAssessmentEventPublisher(KafkaTemplate<String, RiskAssessmentCompletedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishRiskAssessmentCompleted(RiskAssessmentCompletedEvent event) {
        kafkaTemplate.send(TOPIC_RISK_ASSESSMENT_COMPLETED, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish RiskAssessmentCompletedEvent for application #{}: {}",
                                event.getApplicationId(), ex.getMessage(), ex);
                    } else {
                        log.debug("Published RiskAssessmentCompletedEvent for application #{} (risk: {}) to topic {}",
                                event.getApplicationId(), event.getRiskLevel(),
                                TOPIC_RISK_ASSESSMENT_COMPLETED);
                    }
                });
    }
}
