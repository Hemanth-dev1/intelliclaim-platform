package com.intelliclaim.document.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * MongoDB document representing an uploaded file's metadata.
 */
@Document(collection = "documents")
public class Document {

    @Id
    private String documentId;

    /** The loan/claim application this document belongs to. */
    private Long applicationId;

    /** Original filename as uploaded by the user. */
    private String filename;

    /** MIME type of the uploaded file. */
    private String contentType;

    /** Size of the file in bytes. */
    private long size;

    /** Path to the stored file on disk (or object store reference in production). */
    private String storagePath;

    /** Upload timestamp. */
    private Instant uploadedAt;

    /** Current processing status. */
    private DocumentStatus status;

    public Document() {}

    public Document(Long applicationId, String filename, String contentType,
                    long size, String storagePath) {
        this.applicationId = applicationId;
        this.filename = filename;
        this.contentType = contentType;
        this.size = size;
        this.storagePath = storagePath;
        this.uploadedAt = Instant.now();
        this.status = DocumentStatus.UPLOADED;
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

    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }

    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }

    public DocumentStatus getStatus() { return status; }
    public void setStatus(DocumentStatus status) { this.status = status; }
}
