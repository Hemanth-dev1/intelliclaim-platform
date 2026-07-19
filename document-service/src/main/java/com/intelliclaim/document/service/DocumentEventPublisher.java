package com.intelliclaim.document.service;

import com.intelliclaim.document.event.DocumentUploadedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Publishes document-related domain events to Kafka topics.
 */
@Service
public class DocumentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(DocumentEventPublisher.class);

    private static final String TOPIC_DOCUMENT_UPLOADED = "document-uploaded";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public DocumentEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Publish a {@link DocumentUploadedEvent} after a document is successfully uploaded.
     */
    public void publishDocumentUploaded(DocumentUploadedEvent event) {
        kafkaTemplate.send(TOPIC_DOCUMENT_UPLOADED, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish DocumentUploadedEvent for document #{}: {}",
                                event.getDocumentId(), ex.getMessage(), ex);
                    } else {
                        log.debug("Published DocumentUploadedEvent for document #{} to topic {} (partition {}, offset {})",
                                event.getDocumentId(),
                                TOPIC_DOCUMENT_UPLOADED,
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
