package com.intelliclaim.document.dto;

import com.intelliclaim.document.model.Document;
import com.intelliclaim.document.model.DocumentStatus;

import java.time.Instant;

/**
 * API response DTO for document metadata.
 */
public class DocumentResponse {

    private String documentId;
    private Long applicationId;
    private String filename;
    private String contentType;
    private long size;
    private Instant uploadedAt;
    private DocumentStatus status;

    public static DocumentResponse from(Document doc) {
        DocumentResponse r = new DocumentResponse();
        r.documentId = doc.getDocumentId();
        r.applicationId = doc.getApplicationId();
        r.filename = doc.getFilename();
        r.contentType = doc.getContentType();
        r.size = doc.getSize();
        r.uploadedAt = doc.getUploadedAt();
        r.status = doc.getStatus();
        return r;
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

    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }

    public DocumentStatus getStatus() { return status; }
    public void setStatus(DocumentStatus status) { this.status = status; }
}
