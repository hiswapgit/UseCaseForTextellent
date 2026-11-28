package com.company.smsblast.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ConfigurationValidator.
 * 
 * Tests validation logic for LLM provider API keys to ensure:
 * - At least one valid API key is required
 * - Placeholder values are rejected
 * - Empty/null values are rejected
 * - Valid configurations are accepted
 * 
 * Requirements: 15.6 - System SHALL fail startup with descriptive error
 * when required configuration is missing.
 */
@ExtendWith(MockitoExtension.class)
class ConfigurationValidatorTest {

    @InjectMocks
    private ConfigurationValidator validator;

    /**
     * Test that validation succeeds when both API keys are valid.
     */
    @Test
    void testValidationSucceedsWithBothKeysValid() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", "sk-ant-valid-key-12345");
        ReflectionTestUtils.setField(validator, "openaiApiKey", "sk-valid-openai-key-67890");
        ReflectionTestUtils.setField(validator, "googleApiKey", "");

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> validator.run(null));
    }

    /**
     * Test that validation succeeds when only Anthropic key is valid.
     */
    @Test
    void testValidationSucceedsWithOnlyAnthropicKey() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", "sk-ant-valid-key-12345");
        ReflectionTestUtils.setField(validator, "openaiApiKey", "");
        ReflectionTestUtils.setField(validator, "googleApiKey", "");

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> validator.run(null));
    }

    /**
     * Test that validation succeeds when only OpenAI key is valid.
     */
    @Test
    void testValidationSucceedsWithOnlyOpenAiKey() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", "");
        ReflectionTestUtils.setField(validator, "openaiApiKey", "sk-valid-openai-key-67890");
        ReflectionTestUtils.setField(validator, "googleApiKey", "");

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> validator.run(null));
    }

    /**
     * Test that validation fails when both keys are empty.
     */
    @Test
    void testValidationFailsWithBothKeysEmpty() {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", "");
        ReflectionTestUtils.setField(validator, "openaiApiKey", "");
        ReflectionTestUtils.setField(validator, "googleApiKey", "");

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> validator.run(null)
        );
        
        assertTrue(exception.getMessage().contains("No valid LLM provider API key found"));
    }

    /**
     * Test that validation fails when both keys are null.
     */
    @Test
    void testValidationFailsWithBothKeysNull() {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", null);
        ReflectionTestUtils.setField(validator, "openaiApiKey", null);
        ReflectionTestUtils.setField(validator, "googleApiKey", null);

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> validator.run(null)
        );
        
        assertTrue(exception.getMessage().contains("No valid LLM provider API key found"));
    }

    /**
     * Test that validation fails when both keys are placeholder values.
     */
    @Test
    void testValidationFailsWithPlaceholderValues() {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", "your_anthropic_api_key_here");
        ReflectionTestUtils.setField(validator, "openaiApiKey", "your_openai_api_key_here");
        ReflectionTestUtils.setField(validator, "googleApiKey", "your_google_api_key_here");

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> validator.run(null)
        );
        
        assertTrue(exception.getMessage().contains("No valid LLM provider API key found"));
    }

    /**
     * Test that validation fails when one key is placeholder and other is empty.
     */
    @Test
    void testValidationFailsWithMixedInvalidValues() {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", "your_anthropic_api_key_here");
        ReflectionTestUtils.setField(validator, "openaiApiKey", "");
        ReflectionTestUtils.setField(validator, "googleApiKey", "");

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> validator.run(null)
        );
        
        assertTrue(exception.getMessage().contains("No valid LLM provider API key found"));
    }

    /**
     * Test that validation succeeds even with whitespace around valid key.
     */
    @Test
    void testValidationSucceedsWithWhitespaceAroundKey() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", "  sk-ant-valid-key-12345  ");
        ReflectionTestUtils.setField(validator, "openaiApiKey", "");
        ReflectionTestUtils.setField(validator, "googleApiKey", "");

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> validator.run(null));
    }

    /**
     * Test that validation fails when key contains only whitespace.
     */
    @Test
    void testValidationFailsWithOnlyWhitespace() {
        // Arrange
        ReflectionTestUtils.setField(validator, "anthropicApiKey", "   ");
        ReflectionTestUtils.setField(validator, "openaiApiKey", "   ");
        ReflectionTestUtils.setField(validator, "googleApiKey", "   ");

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> validator.run(null)
        );
        
        assertTrue(exception.getMessage().contains("No valid LLM provider API key found"));
    }
}
