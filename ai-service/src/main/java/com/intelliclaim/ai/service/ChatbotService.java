package com.intelliclaim.ai.service;

import com.intelliclaim.ai.dto.ChatbotResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * RAG-powered chatbot that answers questions about IntelliClaim policies.
 * <p>
 * For each question, the service:
 * <ol>
 *   <li>Embeds the question using the same {@code EmbeddingModel} used by the vector store</li>
 *   <li>Performs a similarity search against pgvector to find the top-k most relevant policy snippets</li>
 *   <li>Constructs a prompt with the retrieved context and sends it to the LLM</li>
 *   <li>Returns the grounded answer along with source citations</li>
 * </ol>
 */
@Service
public class ChatbotService {

    private static final Logger log = LoggerFactory.getLogger(ChatbotService.class);

    private static final int TOP_K = 3;
    private static final double SIMILARITY_THRESHOLD = 0.5;

    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    public ChatbotService(VectorStore vectorStore, ChatClient riskAssessmentChatClient) {
        this.vectorStore = vectorStore;
        this.chatClient = riskAssessmentChatClient;
    }

    /**
     * Answer a question grounded in the seeded policy documents.
     * <p>
     * Protected by a {{@link CircuitBreaker}} — if the LLM is unreachable
     * or slow, the circuit opens and {@code fallbackAnswer} returns a
     * friendly unavailable message.
     *
     * @param question the user's natural-language question
     * @return a {@link ChatbotResponse} containing the answer and source citations
     */
    @CircuitBreaker(name = "llmChatCircuitBreaker", fallbackMethod = "fallbackAnswer")
    public ChatbotResponse ask(String question) {
        // 1. Retrieve relevant policy snippets
        List<org.springframework.ai.document.Document> similarDocs = vectorStore.similaritySearch(
                SearchRequest.query(question)
                        .withTopK(TOP_K)
                        .withSimilarityThreshold(SIMILARITY_THRESHOLD)
        );

        if (similarDocs.isEmpty()) {
            log.warn("No relevant policy documents found for question: {}", question);
            return new ChatbotResponse(
                    "I'm sorry, I couldn't find any relevant policy information to answer your question. " +
                    "Please rephrase your question or contact customer support for assistance.",
                    List.of(),
                    "gpt-4o"
            );
        }

        // 2. Build context string from retrieved documents
        String context = similarDocs.stream()
                .map(doc -> "--- Source: " + doc.getMetadata().getOrDefault("source", "unknown") + " ---\n" + doc.getContent())
                .collect(Collectors.joining("\n\n"));

        List<String> sources = similarDocs.stream()
                .map(doc -> (String) doc.getMetadata().getOrDefault("source", "unknown"))
                .distinct()
                .toList();

        log.debug("Retrieved {} documents for question '{}': {}", similarDocs.size(), question, sources);

        // 3. Call LLM with grounded context
        String answer = chatClient.prompt()
                .system("""
                        You are an IntelliClaim policy assistant. Your role is to answer customer questions
                        about loan and insurance policies based SOLELY on the provided context.
                        
                        IMPORTANT RULES:
                        - Only answer using information from the context provided below.
                        - If the context does not contain enough information to answer the question, say:
                          "I don't have enough information to answer that question based on the available policy documents."
                        - Do NOT make up or infer policy details that are not explicitly stated in the context.
                        - Always cite the source policy document name(s) at the end of your answer.
                        - Be concise, clear, and helpful.
                        - If asked about topics outside of policy documents (e.g., general knowledge),
                          politely decline and redirect to the policy documents.
                        """)
                .user("""
                        CONTEXT:
                        %s
                        
                        QUESTION: %s
                        
                        Please answer the question using ONLY the information from the CONTEXT above.
                        """.formatted(context, question))
                .call()
                .content();

        return new ChatbotResponse(answer, sources, "gpt-4o");
    }

    /**
     * Fallback when the circuit is open or the LLM call throws an exception.
     * Returns a polite message explaining the service is temporarily unavailable.
     */
    @SuppressWarnings("unused")
    private ChatbotResponse fallbackAnswer(String question, Throwable t) {
        log.warn("Circuit breaker triggered for chatbot (question: '{}'): {}", question, t.getMessage());

        return new ChatbotResponse(
                "I'm sorry, the policy assistant is temporarily unavailable. " +
                "Please try again later or contact customer support for immediate assistance.",
                List.of(),
                "fallback"
        );
    }
