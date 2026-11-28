package com.company.smsblast.service;

import com.company.smsblast.exception.LlmUpstreamException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ResponseParser component.
 * 
 * Tests cover:
 * - Valid JSON parsing with 3 variants
 * - Markdown code fence stripping
 * - Validation error scenarios (malformed JSON, wrong count, blank variants)
 * 
 * Requirements: 8.1, 8.2, 8.3, 8.4, 8.5, 8.6
 */
class ResponseParserTest {
    
    private ResponseParser responseParser;
    
    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        responseParser = new ResponseParser(objectMapper);
    }
    
    @Test
    void testParseValidJsonWith3Variants() {
        // Given: Valid JSON response with 3 variants
        String rawResponse = "{\"variants\":[\"Variant 1\",\"Variant 2\",\"Variant 3\"]}";
        
        // When: Parse variants
        List<String> variants = responseParser.parseVariants(rawResponse);
        
        // Then: Should return exactly 3 variants
        assertNotNull(variants);
        assertEquals(3, variants.size());
        assertEquals("Variant 1", variants.get(0));
        assertEquals("Variant 2", variants.get(1));
        assertEquals("Variant 3", variants.get(2));
    }
    
    @Test
    void testParseJsonWithMarkdownCodeFences() {
        // Given: JSON wrapped in markdown code fences
        String rawResponse = "```json\n{\"variants\":[\"Variant 1\",\"Variant 2\",\"Variant 3\"]}\n```";
        
        // When: Parse variants
        List<String> variants = responseParser.parseVariants(rawResponse);
        
        // Then: Should strip fences and return 3 variants
        assertNotNull(variants);
        assertEquals(3, variants.size());
        assertEquals("Variant 1", variants.get(0));
        assertEquals("Variant 2", variants.get(1));
        assertEquals("Variant 3", variants.get(2));
    }
    
    @Test
    void testParseJsonWithCodeFencesNoLanguage() {
        // Given: JSON wrapped in code fences without 'json' marker
        String rawResponse = "```\n{\"variants\":[\"Variant 1\",\"Variant 2\",\"Variant 3\"]}\n```";
        
        // When: Parse variants
        List<String> variants = responseParser.parseVariants(rawResponse);
        
        // Then: Should strip fences and return 3 variants
        assertNotNull(variants);
        assertEquals(3, variants.size());
    }
    
    @Test
    void testParseMalformedJsonThrowsException() {
        // Given: Malformed JSON
        String rawResponse = "{\"variants\":\"not an array\"}";
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("missing 'variants' array"));
    }
    
    @Test
    void testParseInvalidJsonThrowsException() {
        // Given: Invalid JSON syntax
        String rawResponse = "{invalid json}";
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("Failed to parse LLM response as JSON"));
    }
    
    @Test
    void testParseFewerThan3VariantsThrowsException() {
        // Given: JSON with only 2 variants
        String rawResponse = "{\"variants\":[\"Variant 1\",\"Variant 2\"]}";
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("Expected exactly 3 variants, but got 2"));
    }
    
    @Test
    void testParseMoreThan3VariantsThrowsException() {
        // Given: JSON with 4 variants
        String rawResponse = "{\"variants\":[\"Variant 1\",\"Variant 2\",\"Variant 3\",\"Variant 4\"]}";
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("Expected exactly 3 variants, but got 4"));
    }
    
    @Test
    void testParseBlankVariantThrowsException() {
        // Given: JSON with one blank variant
        String rawResponse = "{\"variants\":[\"Variant 1\",\"  \",\"Variant 3\"]}";
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("Variant at index 1 is blank"));
    }
    
    @Test
    void testParseNullVariantThrowsException() {
        // Given: JSON with one null variant
        String rawResponse = "{\"variants\":[\"Variant 1\",null,\"Variant 3\"]}";
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("Variant at index 1 is null"));
    }
    
    @Test
    void testParseNullResponseThrowsException() {
        // Given: Null response
        String rawResponse = null;
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("null or blank response"));
    }
    
    @Test
    void testParseBlankResponseThrowsException() {
        // Given: Blank response
        String rawResponse = "   ";
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("null or blank response"));
    }
    
    @Test
    void testParseMissingVariantsArrayThrowsException() {
        // Given: JSON without variants key
        String rawResponse = "{\"data\":[\"Variant 1\",\"Variant 2\",\"Variant 3\"]}";
        
        // When/Then: Should throw LlmUpstreamException
        LlmUpstreamException exception = assertThrows(
            LlmUpstreamException.class,
            () -> responseParser.parseVariants(rawResponse)
        );
        
        assertTrue(exception.getMessage().contains("missing 'variants' array"));
    }
    
    @Test
    void testParseVariantsWithWhitespace() {
        // Given: Variants with leading/trailing whitespace (should be preserved)
        String rawResponse = "{\"variants\":[\"  Variant 1  \",\"Variant 2\",\"Variant 3\"]}";
        
        // When: Parse variants
        List<String> variants = responseParser.parseVariants(rawResponse);
        
        // Then: Whitespace should be preserved in the actual text
        assertNotNull(variants);
        assertEquals(3, variants.size());
        assertEquals("  Variant 1  ", variants.get(0));
    }
}
