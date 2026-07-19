package com.intelliclaim.ai.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the Spring AI {@link ChatClient} used to interact with the LLM.
 * <p>
 * Uses the auto-configured {@link ChatClient.Builder} which inherits observability
 * (Micrometer), retry configuration, and any registered
 * {@code ChatClientBuilderCustomizer} beans automatically.
 */
@Configuration
public class ChatClientConfig {

    private static final Logger log = LoggerFactory.getLogger(ChatClientConfig.class);

    @Bean
    public ChatClient riskAssessmentChatClient(ChatClient.Builder builder) {
        log.info("Initializing ChatClient for risk assessment (model configured via spring.ai.openai.chat.options.model)");
        return builder
                .defaultSystem("""
                        You are a senior loan risk analyst at IntelliClaim, a financial services company.
                        Analyze loan applications and provide a risk assessment.
                        """)
                .build();
    }
}
