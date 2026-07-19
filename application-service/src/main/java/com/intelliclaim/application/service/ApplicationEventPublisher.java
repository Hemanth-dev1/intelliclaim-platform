package com.intelliclaim.application.service;

import com.intelliclaim.application.event.ApplicationSubmittedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Publishes domain events to Kafka topics.
 * <p>
 * Each event is serialized as JSON and sent asynchronously.
 */
@Service
public class ApplicationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ApplicationEventPublisher.class);

    private static final String TOPIC_APPLICATION_SUBMITTED = "application-submitted";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public ApplicationEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Publish an {@link ApplicationSubmittedEvent} after a new application is created.
     */
    public void publishApplicationSubmitted(ApplicationSubmittedEvent event) {
        kafkaTemplate.send(TOPIC_APPLICATION_SUBMITTED, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish ApplicationSubmittedEvent for application #{}: {}",
                                event.getApplicationId(), ex.getMessage(), ex);
                    } else {
                        log.debug("Published ApplicationSubmittedEvent for application #{} to topic {} (partition {}, offset {})",
                                event.getApplicationId(),
                                TOPIC_APPLICATION_SUBMITTED,
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
