package com.intelliclaim.ai.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for the RAG chatbot endpoint.
 */
public class ChatbotRequest {

    @NotBlank(message = "Question must not be blank")
    private String question;

    public ChatbotRequest() {}

    public ChatbotRequest(String question) {
        this.question = question;
    }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
}
