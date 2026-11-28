package com.company.smsblast.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * LLM Configuration for Spring AI ChatClient integration.
 * 
 * Automatically detects which API key is configured and uses that provider.
 * Invalid or placeholder API keys are ignored.
 * 
 * Priority order when multiple keys are set: Anthropic > OpenAI
 */
@Configuration
public class LlmConfiguration {

    private static final Logger log = LoggerFactory.getLogger(LlmConfiguration.class);

    @Value("${spring.ai.anthropic.api-key:}")
    private String anthropicApiKey;

    @Value("${spring.ai.openai.api-key:}")
    private String openaiApiKey;

    /**
     * Creates a ChatClient bean using the first available valid ChatModel.
     * 
     * Spring injects all available ChatModel beans. We select the one
     * whose API key is properly configured.
     * 
     * @param chatModels all available ChatModel beans injected by Spring
     * @return configured ChatClient instance
     */
    @Bean
    public ChatClient chatClient(List<ChatModel> chatModels) {
        log.info("Available ChatModel beans: {}", chatModels.size());
        
        // Log available models
        for (ChatModel model : chatModels) {
            log.debug("Found ChatModel: {}", model.getClass().getSimpleName());
        }

        ChatModel selectedModel = null;
        String providerName = null;

        // Find the model that matches a valid API key
        for (ChatModel model : chatModels) {
            String modelClass = model.getClass().getSimpleName().toLowerCase();
            
            // Check Anthropic (highest priority)
            if (modelClass.contains("anthropic")) {
                if (isValidApiKey(anthropicApiKey)) {
                    selectedModel = model;
                    providerName = "Anthropic Claude";
                    break;
                }
            }
            // Check OpenAI
            else if (modelClass.contains("openai")) {
                if (isValidApiKey(openaiApiKey)) {
                    if (selectedModel == null) {
                        selectedModel = model;
                        providerName = "OpenAI GPT";
                    }
                }
            }
        }

        if (selectedModel == null) {
            StringBuilder sb = new StringBuilder("No valid LLM provider found.\n\n");
            sb.append("API Key Status:\n");
            sb.append("  - ANTHROPIC_API_KEY: ").append(getKeyStatus(anthropicApiKey)).append("\n");
            sb.append("  - OPENAI_API_KEY: ").append(getKeyStatus(openaiApiKey)).append("\n\n");
            sb.append("Please set at least one valid API key in environment variables.\n\n");
            sb.append("Get a free API key:\n");
            sb.append("  - OpenAI: https://platform.openai.com/api-keys (free $5 trial credit)\n");
            sb.append("  - Anthropic: https://console.anthropic.com/ (free trial available)");
            
            throw new IllegalStateException(sb.toString());
        }

        log.info("✅ ChatClient configured with provider: {}", providerName);
        return ChatClient.create(selectedModel);
    }

    /**
     * Check if an API key is valid (non-null, non-empty, not a placeholder).
     */
    private boolean isValidApiKey(String apiKey) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return false;
        }
        String trimmed = apiKey.trim().toLowerCase();
        
        // Reject common placeholder/invalid patterns
        if (trimmed.equals("disabled") ||
            trimmed.startsWith("your_") || 
            trimmed.startsWith("your-") ||
            trimmed.contains("api_key_here") ||
            trimmed.contains("api-key-here") ||
            trimmed.contains("placeholder") ||
            trimmed.equals("changeme") ||
            trimmed.equals("xxx") ||
            trimmed.equals("todo") ||
            trimmed.equals("null") ||
            trimmed.equals("none") ||
            trimmed.length() < 10) {
            return false;
        }
        
        return true;
    }

    /**
     * Get human-readable status of an API key.
     */
    private String getKeyStatus(String apiKey) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return "NOT SET";
        }
        if (!isValidApiKey(apiKey)) {
            return "INVALID (placeholder or too short)";
        }
        String masked = apiKey.substring(0, Math.min(8, apiKey.length())) + "***";
        return "VALID (" + masked + ")";
    }
}
