package com.intelliclaim.document.event;

import java.time.Instant;

/**
 * Event published to Kafka when a document is successfully uploaded.
 */
public class DocumentUploadedEvent {

    private String documentId;
    private Long applicationId;
    private String filename;
    private String contentType;
    private long size;
    private Instant timestamp;

    public DocumentUploadedEvent() {}

    public DocumentUploadedEvent(String documentId, Long applicationId,
                                 String filename, String contentType, long size) {
        this.documentId = documentId;
        this.applicationId = applicationId;
        this.filename = filename;
        this.contentType = contentType;
        this.size = size;
        this.timestamp = Instant.now();
    }

    // --- Getters & Setters ---

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
