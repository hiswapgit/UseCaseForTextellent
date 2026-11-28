package com.company.smsblast;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot application class for the AI Text Content Generator.
 * This application provides SMS campaign content generation using LLM providers
 * (Anthropic Claude or OpenAI GPT) via Spring AI framework.
 * 
 * Note: Vertex AI Gemini is excluded as it requires Google Cloud setup.
 * Use ANTHROPIC_API_KEY or OPENAI_API_KEY environment variables.
 */
@SpringBootApplication(exclude = {
    org.springframework.ai.autoconfigure.vertexai.gemini.VertexAiGeminiAutoConfiguration.class
})
public class SmsBlastApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmsBlastApplication.class, args);
    }
}
