package com.intelliclaim.ai.controller;

import com.intelliclaim.ai.dto.ChatbotRequest;
import com.intelliclaim.ai.dto.ChatbotResponse;
import com.intelliclaim.ai.service.ChatbotService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * REST controller for the RAG-powered policy chatbot.
 * <p>
 * Gateway route: {@code stripPrefix(1)} transforms
 * {@code POST /api/ai/chatbot/ask} → {@code POST /ai/chatbot/ask}.
 */
@RestController
@RequestMapping("/ai/chatbot")
public class ChatbotController {

    private static final Logger log = LoggerFactory.getLogger(ChatbotController.class);

    private final ChatbotService chatbotService;

    public ChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    /**
     * POST /ai/chatbot/ask — ask a question about IntelliClaim policies.
     * <p>
     * The question is answered using RAG: the service retrieves the most relevant
     * policy snippets from the pgvector store and passes them as context to the LLM.
     */
    @PostMapping("/ask")
    public ResponseEntity<?> ask(@Valid @RequestBody ChatbotRequest request) {
        log.info("Chatbot question received: {}", request.getQuestion());
        try {
            ChatbotResponse response = chatbotService.ask(request.getQuestion());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Chatbot failed for question '{}': {}", request.getQuestion(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(errorBody("Failed to process question: " + e.getMessage()));
        }
    }

    // ---------- Helpers ----------

    private Map<String, Object> errorBody(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Internal Server Error");
        body.put("message", message);
        return body;
    }
}
