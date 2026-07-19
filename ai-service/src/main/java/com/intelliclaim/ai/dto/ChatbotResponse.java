package com.intelliclaim.ai.dto;

import java.util.List;

/**
 * Response from the RAG chatbot endpoint.
 */
public class ChatbotResponse {

    private String answer;
    private List<String> sources;
    private String model;

    public ChatbotResponse() {}

    public ChatbotResponse(String answer, List<String> sources, String model) {
        this.answer = answer;
        this.sources = sources;
        this.model = model;
    }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }

    public List<String> getSources() { return sources; }
    public void setSources(List<String> sources) { this.sources = sources; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
}
