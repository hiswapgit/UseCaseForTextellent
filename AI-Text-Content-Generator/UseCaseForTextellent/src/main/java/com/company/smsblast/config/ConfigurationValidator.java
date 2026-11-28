package com.company.smsblast.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Configuration validator that runs after application startup to ensure
 * at least one LLM provider API key is properly configured.
 * 
 * This validator implements ApplicationRunner to perform validation after
 * the Spring context is fully initialized but before the application starts
 * accepting requests.
 * 
 * Requirements: 15.6 - System SHALL fail startup with descriptive error
 * when required configuration is missing.
 */
@Component
public class ConfigurationValidator implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(ConfigurationValidator.class);

    @Value("${spring.ai.anthropic.api-key:}")
    private String anthropicApiKey;

    @Value("${spring.ai.openai.api-key:}")
    private String openaiApiKey;

    @Value("${spring.ai.vertex.ai.gemini.api-key:}")
    private String googleApiKey;

    /**
     * Validates that at least one LLM provider API key is configured.
     * 
     * A valid API key must be:
     * - Non-null
     * - Non-empty after trimming
     * - Not a placeholder value (e.g., "your_anthropic_api_key_here", "disabled")
     * - At least 10 characters long
     * 
     * @param args application arguments (not used)
     * @throws IllegalStateException if no valid API key is found
     */
    @Override
    public void run(ApplicationArguments args) throws Exception {
        logger.info("Validating LLM provider configuration...");

        boolean anthropicValid = isValidApiKey(anthropicApiKey);
        boolean openaiValid = isValidApiKey(openaiApiKey);
        boolean googleValid = isValidApiKey(googleApiKey);

        if (!anthropicValid && !openaiValid && !googleValid) {
            String errorMessage = "No valid LLM provider API key found. " +
                    "Please set either ANTHROPIC_API_KEY, OPENAI_API_KEY, or GOOGLE_API_KEY environment variable.";
            logger.error(errorMessage);
            throw new IllegalStateException(errorMessage);
        }

        // Log which providers are configured
        StringBuilder configuredProviders = new StringBuilder("Configuration validation successful: ");
        if (googleValid) configuredProviders.append("Google Gemini ");
        if (anthropicValid) configuredProviders.append("Anthropic ");
        if (openaiValid) configuredProviders.append("OpenAI ");
        configuredProviders.append("API key(s) configured.");
        
        logger.info(configuredProviders.toString());
    }

    /**
     * Checks if an API key is valid (non-null, non-empty, and not a placeholder).
     * 
     * @param apiKey the API key to validate
     * @return true if the API key is valid, false otherwise
     */
    private boolean isValidApiKey(String apiKey) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return false;
        }

        String trimmed = apiKey.trim().toLowerCase();
        
        // Check for common placeholder values
        if (trimmed.equals("disabled") ||
            trimmed.equals("your_anthropic_api_key_here") || 
            trimmed.equals("your_openai_api_key_here") ||
            trimmed.equals("your_google_api_key_here") ||
            trimmed.startsWith("your_") ||
            trimmed.startsWith("your-") ||
            trimmed.contains("placeholder") ||
            trimmed.equals("changeme") ||
            trimmed.equals("xxx") ||
            trimmed.equals("null") ||
            trimmed.equals("none") ||
            trimmed.length() < 10) {
            return false;
        }

        return true;
    }
}
