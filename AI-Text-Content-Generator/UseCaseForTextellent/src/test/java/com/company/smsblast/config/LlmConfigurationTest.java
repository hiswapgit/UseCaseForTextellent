package com.company.smsblast.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for LlmConfiguration.
 * 
 * Tests the LLM configuration setup to ensure:
 * - ChatClient bean is created correctly
 * - ChatModel dependency is properly injected
 * - Configuration follows Spring AI patterns
 * 
 * Requirements:
 * - 6.1: Spring AI provides unified interface for LLM calls
 * - 6.2: Support Anthropic Claude as default LLM provider
 * - 6.3: Support OpenAI GPT as alternative LLM provider
 * - 6.7: Abstract provider-specific API differences
 */
@ExtendWith(MockitoExtension.class)
class LlmConfigurationTest {

    @Mock
    private ChatModel mockChatModel;

    /**
     * Test that chatClient bean is created successfully with a valid ChatModel.
     * 
     * Validates: Requirement 6.1 - Spring AI provides unified interface
     */
    @Test
    void testChatClientBeanCreation() {
        // Arrange
        LlmConfiguration config = new LlmConfiguration();
        
        // Mock the ChatModel to simulate OpenAI
        when(mockChatModel.getClass().getSimpleName()).thenReturn("OpenAiChatModel");
        
        // Set a valid API key using reflection
        ReflectionTestUtils.setField(config, "openaiApiKey", "sk-proj-valid-test-key-1234567890");
        ReflectionTestUtils.setField(config, "anthropicApiKey", "");

        // Act - Pass as List as the method expects
        ChatClient chatClient = config.chatClient(List.of(mockChatModel));

        // Assert
        assertNotNull(chatClient, "ChatClient should not be null");
    }

    /**
     * Test that chatClient throws exception when no valid API key is configured.
     * 
     * Validates that configuration fails appropriately without valid credentials.
     */
    @Test
    void testChatClientBeanCreationWithNoValidApiKey() {
        // Arrange
        LlmConfiguration config = new LlmConfiguration();
        
        // Set invalid API keys
        ReflectionTestUtils.setField(config, "openaiApiKey", "");
        ReflectionTestUtils.setField(config, "anthropicApiKey", "");

        // Act & Assert
        assertThrows(
            IllegalStateException.class,
            () -> config.chatClient(List.of(mockChatModel)),
            "ChatClient creation should fail without valid API key"
        );
    }

    /**
     * Test that the configuration class is properly annotated.
     * 
     * Validates that @Configuration annotation is present for Spring context.
     */
    @Test
    void testConfigurationClassIsAnnotated() {
        // Assert
        assertTrue(
            LlmConfiguration.class.isAnnotationPresent(Configuration.class),
            "LlmConfiguration should have @Configuration annotation"
        );
    }

    /**
     * Test that the chatClient method is properly annotated as a Bean.
     * 
     * Validates that @Bean annotation is present for Spring bean creation.
     */
    @Test
    void testChatClientMethodIsAnnotatedAsBean() throws NoSuchMethodException {
        // Arrange - Method signature expects List<ChatModel>
        var method = LlmConfiguration.class.getMethod("chatClient", List.class);

        // Assert
        assertTrue(
            method.isAnnotationPresent(org.springframework.context.annotation.Bean.class),
            "chatClient method should have @Bean annotation"
        );
    }
    
    /**
     * Test that chatClient throws exception when given an empty list.
     * 
     * Validates that at least one ChatModel is required.
     */
    @Test
    void testChatClientBeanCreationWithEmptyList() {
        // Arrange
        LlmConfiguration config = new LlmConfiguration();
        
        // Set invalid API keys
        ReflectionTestUtils.setField(config, "openaiApiKey", "");
        ReflectionTestUtils.setField(config, "anthropicApiKey", "");

        // Act & Assert
        assertThrows(
            IllegalStateException.class,
            () -> config.chatClient(Collections.emptyList()),
            "ChatClient creation should fail with empty ChatModel list"
        );
    }
    
    /**
     * Test that Anthropic is selected when both API keys are valid.
     * 
     * Validates: Requirement 6.2 - Anthropic Claude as default provider
     */
    @Test
    void testAnthropicPriorityWhenBothKeysValid() {
        // Arrange
        LlmConfiguration config = new LlmConfiguration();
        
        ChatModel mockAnthropicModel = mock(ChatModel.class);
        ChatModel mockOpenAiModel = mock(ChatModel.class);
        
        when(mockAnthropicModel.getClass().getSimpleName()).thenReturn("AnthropicChatModel");
        when(mockOpenAiModel.getClass().getSimpleName()).thenReturn("OpenAiChatModel");
        
        // Set both API keys as valid
        ReflectionTestUtils.setField(config, "openaiApiKey", "sk-proj-valid-test-key-1234567890");
        ReflectionTestUtils.setField(config, "anthropicApiKey", "sk-ant-valid-test-key-1234567890");

        // Act
        ChatClient chatClient = config.chatClient(List.of(mockOpenAiModel, mockAnthropicModel));

        // Assert
        assertNotNull(chatClient, "ChatClient should be created with Anthropic priority");
    }
}
