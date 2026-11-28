package com.company.smsblast.service;

import com.company.smsblast.exception.LlmUpstreamException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Component responsible for parsing and validating LLM JSON responses.
 * 
 * This parser handles responses that may be wrapped in markdown code fences,
 * extracts the variants array from the JSON structure, and validates that
 * exactly 3 non-blank variants are present.
 * 
 * Expected JSON format: {"variants":["variant1","variant2","variant3"]}
 * 
 * Requirements: 8.1, 8.2, 8.3, 8.4, 8.5, 8.6
 */
@Component
public class ResponseParser {
    
    private final ObjectMapper objectMapper;
    
    /**
     * Constructs a ResponseParser with the specified ObjectMapper.
     * 
     * @param objectMapper Jackson ObjectMapper for JSON parsing
     */
    public ResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }
    
    /**
     * Parse LLM response and extract exactly 3 non-blank variants.
     * 
     * This method:
     * 1. Strips markdown code fences if present (```json ... ```)
     * 2. Parses the JSON using Jackson ObjectMapper
     * 3. Extracts the "variants" array
     * 4. Validates that exactly 3 variants are present
     * 5. Validates that no variant is null or blank after trimming
     * 
     * @param rawResponse the raw text response from the LLM
     * @return list of exactly 3 non-blank variant strings
     * @throws LlmUpstreamException if parsing fails, variant count is wrong, or any variant is blank/null
     */
    public List<String> parseVariants(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new LlmUpstreamException("LLM returned null or blank response");
        }
        
        // Step 1: Strip markdown code fences if present
        String cleanedResponse = stripCodeFences(rawResponse);
        
        // Step 2: Parse JSON using Jackson ObjectMapper
        JsonNode rootNode;
        try {
            rootNode = objectMapper.readTree(cleanedResponse);
        } catch (Exception e) {
            throw new LlmUpstreamException("Failed to parse LLM response as JSON: " + e.getMessage(), e);
        }
        
        // Step 3: Extract variants array
        JsonNode variantsNode = rootNode.get("variants");
        if (variantsNode == null || !variantsNode.isArray()) {
            throw new LlmUpstreamException("LLM response missing 'variants' array");
        }
        
        // Step 4: Validate exactly 3 variants
        int variantCount = variantsNode.size();
        if (variantCount != 3) {
            throw new LlmUpstreamException(
                String.format("Expected exactly 3 variants, but got %d", variantCount)
            );
        }
        
        // Step 5: Extract and validate each variant
        List<String> variants = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            JsonNode variantNode = variantsNode.get(i);
            
            // Check for null variant
            if (variantNode == null || variantNode.isNull()) {
                throw new LlmUpstreamException(
                    String.format("Variant at index %d is null", i)
                );
            }
            
            // Extract text value
            String variantText = variantNode.asText();
            
            // Check for blank variant after trimming
            if (variantText == null || variantText.trim().isEmpty()) {
                throw new LlmUpstreamException(
                    String.format("Variant at index %d is blank", i)
                );
            }
            
            variants.add(variantText);
        }
        
        return variants;
    }
    
    /**
     * Strip markdown code fences from JSON response.
     * 
     * Some LLMs may wrap their JSON output in markdown code fences like:
     * ```json
     * {"variants":["...","...","..."]}
     * ```
     * 
     * This method removes those fences and returns the cleaned JSON string.
     * 
     * @param response raw response potentially wrapped in code fences
     * @return cleaned JSON string with fences removed and whitespace trimmed
     */
    private String stripCodeFences(String response) {
        String cleaned = response.trim();
        
        // Check if response starts with ```json or just ```
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring("```json".length());
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring("```".length());
        }
        
        // Check if response ends with ```
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - "```".length());
        }
        
        return cleaned.trim();
    }
}
