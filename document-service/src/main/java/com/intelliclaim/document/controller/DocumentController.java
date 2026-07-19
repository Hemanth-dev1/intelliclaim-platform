package com.intelliclaim.document.controller;

import com.intelliclaim.document.dto.DocumentResponse;
import com.intelliclaim.document.model.Document;
import com.intelliclaim.document.service.DocumentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/documents")
public class DocumentController {

    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    /**
     * Upload a document for a given application.
     * <p>
     * Expects a multipart form with:
     * <ul>
     *   <li>{@code file} — the document to upload</li>
     *   <li>{@code applicationId} — the target application ID</li>
     * </ul>
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadDocument(
            @RequestParam("applicationId") Long applicationId,
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(errorBody("Uploaded file is empty"));
        }

        try {
            Document document = documentService.uploadDocument(applicationId, file);
            return ResponseEntity.status(HttpStatus.CREATED).body(DocumentResponse.from(document));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
        } catch (RuntimeException e) {
            log.error("Document upload failed for applicationId={}: {}", applicationId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorBody("Failed to upload document"));
        }
    }

    /**
     * Get document metadata by document ID.
     */
    @GetMapping("/{documentId}")
    public ResponseEntity<?> getDocument(@PathVariable String documentId) {
        return documentService.getDocument(documentId)
                .map(doc -> ResponseEntity.ok(DocumentResponse.from(doc)))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * List all documents for a given application.
     */
    @GetMapping
    public ResponseEntity<List<DocumentResponse>> getDocumentsByApplication(
            @RequestParam("applicationId") Long applicationId) {

        List<DocumentResponse> documents = documentService.getDocumentsByApplicationId(applicationId)
                .stream()
                .map(DocumentResponse::from)
                .toList();
        return ResponseEntity.ok(documents);
    }

    // ---------- Helpers ----------

    private Map<String, Object> errorBody(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Bad Request");
        body.put("message", message);
        return body;
    }
}
