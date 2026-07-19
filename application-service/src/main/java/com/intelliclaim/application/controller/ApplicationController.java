package com.intelliclaim.application.controller;

import com.intelliclaim.application.dto.*;
import com.intelliclaim.application.service.ApplicationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/applications")
public class ApplicationController {

    private static final Logger log = LoggerFactory.getLogger(ApplicationController.class);

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /**
     * POST /applications — create a new loan application (Customer only).
     */
    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody CreateApplicationRequest request,
                                    Authentication authentication) {
        try {
            Long customerId = Long.parseLong(authentication.getName());
            ApplicationResponse response = applicationService.create(request, customerId);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
        }
    }

    /**
     * GET /applications/{id} — view a single application.
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        try {
            ApplicationResponse response = applicationService.getById(id);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorBody(e.getMessage()));
        }
    }

    /**
     * GET /applications — list applications (paginated, role-aware).
     */
    @GetMapping
    public ResponseEntity<PagedResponse<ApplicationResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        Long currentUserId = Long.parseLong(authentication.getName());
        String currentUserRole = authentication.getAuthorities().iterator().next()
                .getAuthority().replace("ROLE_", "");

        PagedResponse<ApplicationResponse> response =
                applicationService.list(page, size, currentUserId, currentUserRole);
        return ResponseEntity.ok(response);
    }

    /**
     * PUT /applications/{id}/status — update application status (Agent/Underwriter only).
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id,
                                          @Valid @RequestBody UpdateStatusRequest request) {
        try {
            ApplicationResponse response = applicationService.updateStatus(id, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(errorBody(e.getMessage()));
        }
    }

    // ---------- Helpers ----------

    private Map<String, Object> errorBody(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Bad Request");
        body.put("message", message);
        return body;
    }
}
