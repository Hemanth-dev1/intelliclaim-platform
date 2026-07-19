package com.intelliclaim.document.service;

import com.intelliclaim.document.event.DocumentUploadedEvent;
import com.intelliclaim.document.model.Document;
import com.intelliclaim.document.repository.DocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Handles document upload, filesystem storage, metadata persistence, and event publishing.
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final DocumentRepository documentRepository;
    private final DocumentEventPublisher eventPublisher;
    private final Path uploadDir;

    public DocumentService(DocumentRepository documentRepository,
                           DocumentEventPublisher eventPublisher,
                           @Value("${app.document.upload-dir}") String uploadDirPath) {
        this.documentRepository = documentRepository;
        this.eventPublisher = eventPublisher;
        this.uploadDir = Path.of(uploadDirPath);

        // Ensure the upload directory exists
        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload directory: " + uploadDirPath, e);
        }
    }

    /**
     * Upload a document, store it to disk, persist metadata in MongoDB, and publish an event.
     *
     * @param applicationId the loan/claim application this document belongs to
     * @param file          the uploaded multipart file
     * @return the persisted Document metadata
     */
    public Document uploadDocument(Long applicationId, MultipartFile file) {
        // Validate file
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        // Generate a unique filename to avoid collisions
        String uniqueFilename = UUID.randomUUID() + "_" + sanitizeFilename(file.getOriginalFilename());
        String storagePath = uploadDir.resolve(uniqueFilename).toString();

        try {
            // Copy the file to the upload directory
            Files.copy(file.getInputStream(), Path.of(storagePath), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("Failed to store file {}: {}", uniqueFilename, e.getMessage(), e);
            throw new RuntimeException("Failed to store uploaded file", e);
        }

        // Build and persist metadata
        Document document = new Document(
                applicationId,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize(),
                storagePath
        );
        document = documentRepository.save(document);

        log.info("Document uploaded: id={}, applicationId={}, filename={}, size={}",
                document.getDocumentId(), applicationId, file.getOriginalFilename(), file.getSize());

        // Publish event
        DocumentUploadedEvent event = new DocumentUploadedEvent(
                document.getDocumentId(),
                applicationId,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize()
        );
        eventPublisher.publishDocumentUploaded(event);

        return document;
    }

    /**
     * Retrieve document metadata by ID.
     */
    public Optional<Document> getDocument(String documentId) {
        return documentRepository.findById(documentId);
    }

    /**
     * List all documents for a given application.
     */
    public List<Document> getDocumentsByApplicationId(Long applicationId) {
        return documentRepository.findByApplicationId(applicationId);
    }

    // ---------- Helpers ----------

    private String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "unnamed";
        }
        // Remove path traversal characters
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
