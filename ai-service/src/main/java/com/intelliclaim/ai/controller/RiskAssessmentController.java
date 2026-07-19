package com.intelliclaim.ai.controller;

import com.intelliclaim.ai.dto.RiskAssessmentResponse;
import com.intelliclaim.ai.service.RiskAssessmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * REST controller for risk assessment queries.
 * <p>
 * The gateway {@code stripPrefix(1)} transforms:
 * {@code GET /api/ai/risk-assessments/{id}} → {@code GET /ai/risk-assessments/{id}}
 */
@RestController
@RequestMapping("/ai")
public class RiskAssessmentController {

    private static final Logger log = LoggerFactory.getLogger(RiskAssessmentController.class);

    private final RiskAssessmentService riskAssessmentService;

    public RiskAssessmentController(RiskAssessmentService riskAssessmentService) {
        this.riskAssessmentService = riskAssessmentService;
    }

    /**
     * GET /ai/risk-assessments/{applicationId} — fetch the risk assessment for an application.
     */
    @GetMapping("/risk-assessments/{applicationId}")
    public ResponseEntity<?> getByApplicationId(@PathVariable Long applicationId) {
        try {
            RiskAssessmentResponse response = riskAssessmentService.getByApplicationId(applicationId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorBody(e.getMessage()));
        }
    }

    // ---------- Helpers ----------

    private Map<String, Object> errorBody(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Not Found");
        body.put("message", message);
        return body;
    }
}
