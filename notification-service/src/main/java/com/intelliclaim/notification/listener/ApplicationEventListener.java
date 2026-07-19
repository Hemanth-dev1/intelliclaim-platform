package com.intelliclaim.notification.listener;

import com.intelliclaim.notification.event.ApplicationSubmittedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Listens to loan/claim application events and simulates sending
 * email/SMS notifications by logging them.
 */
@Component
public class ApplicationEventListener {

    private static final Logger log = LoggerFactory.getLogger(ApplicationEventListener.class);

    @KafkaListener(topics = "application-submitted", groupId = "${spring.kafka.consumer.group-id}")
    public void onApplicationSubmitted(ApplicationSubmittedEvent event) {
        log.info(
                "Notification: Application {} submitted, confirmation sent to customer {} | "
                        + "Amount: ${}, Type: {}, Timestamp: {}",
                event.getApplicationId(),
                event.getCustomerId(),
                event.getLoanAmount() != null ? event.getLoanAmount().toPlainString() : "N/A",
                event.getLoanType(),
                event.getTimestamp()
        );
    }
}
