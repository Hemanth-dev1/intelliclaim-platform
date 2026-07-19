package com.intelliclaim.ai.listener;

import com.intelliclaim.ai.event.ApplicationSubmittedEvent;
import com.intelliclaim.ai.service.RiskAssessmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Listens to the {@code application-submitted} Kafka topic and triggers
 * the AI-powered risk assessment pipeline for each new application.
 */
@Component
public class ApplicationEventListener {

    private static final Logger log = LoggerFactory.getLogger(ApplicationEventListener.class);

    private final RiskAssessmentService riskAssessmentService;

    public ApplicationEventListener(RiskAssessmentService riskAssessmentService) {
        this.riskAssessmentService = riskAssessmentService;
    }

    @KafkaListener(topics = "application-submitted", groupId = "${spring.kafka.consumer.group-id}")
    public void onApplicationSubmitted(ApplicationSubmittedEvent event) {
        log.info("Received ApplicationSubmittedEvent for application #{}", event.getApplicationId());
        riskAssessmentService.processApplication(event);
    }
}
