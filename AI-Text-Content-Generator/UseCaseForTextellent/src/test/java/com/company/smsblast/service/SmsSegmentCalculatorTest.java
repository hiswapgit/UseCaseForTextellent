package com.company.smsblast.service;

import com.company.smsblast.domain.SmsEncoding;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SmsSegmentCalculator.
 * 
 * Verifies:
 * - GSM-7 character detection and encoding
 * - UCS-2 character detection and encoding
 * - Segment calculation for different text lengths
 * - Handling of empty and null input
 * - Accurate character unit counting
 * 
 * Requirements: 3.1-3.13
 */
class SmsSegmentCalculatorTest {

    private SmsSegmentCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new SmsSegmentCalculator();
    }

    /**
     * Test that empty string returns 0 segments.
     * Requirement 3.10
     */
    @Test
    void testEmptyStringReturnsZeroSegments() {
        SmsSegmentCalculator.Result result = calculator.analyze("");
        
        assertEquals(SmsEncoding.GSM7, result.encoding());
        assertEquals(0, result.length());
        assertEquals(0, result.segments());
    }

    /**
     * Test that null string returns 0 segments.
     * Requirement 3.10
     */
    @Test
    void testNullStringReturnsZeroSegments() {
        SmsSegmentCalculator.Result result = calculator.analyze(null);
        
        assertEquals(SmsEncoding.GSM7, result.encoding());
        assertEquals(0, result.length());
        assertEquals(0, result.segments());
    }

    /**
     * Test basic GSM-7 text detection.
     * Requirements 3.1, 3.3
     */
    @Test
    void testBasicGsm7Text() {
        SmsSegmentCalculator.Result result = calculator.analyze("Hello World");
        
        assertEquals(SmsEncoding.GSM7, result.encoding());
        assertEquals(11, result.length());
        assertEquals(1, result.segments());
    }

    /**
     * Test GSM-7 extension characters count as 2 units.
     * Requirements 3.2, 3.4
     */
    @Test
    void testGsm7ExtensionCharacters() {
        SmsSegmentCalculator.Result result = calculator.analyze("€"); // Euro sign is extension char
        
        assertEquals(SmsEncoding.GSM7, result.encoding());
        assertEquals(2, result.length()); // Extension char counts as 2
        assertEquals(1, result.segments());
    }

    /**
     * Test that Unicode emoji forces UCS-2 encoding.
     * Requirements 3.5, 3.11
     */
    @Test
    void testEmojiForceUcs2() {
        SmsSegmentCalculator.Result result = calculator.analyze("Hello 😀");
        
        assertEquals(SmsEncoding.UCS2, result.encoding());
        assertEquals(8, result.length()); // "Hello 😀" = 7 chars + 1 for emoji surrogate pair
        assertEquals(1, result.segments());
    }

    /**
     * Test that smart quotes force UCS-2 encoding.
     * Requirements 3.5, 3.12
     */
    @Test
    void testSmartQuotesForceUcs2() {
        SmsSegmentCalculator.Result result = calculator.analyze("Hello \u201Cworld\u201D");
        
        assertEquals(SmsEncoding.UCS2, result.encoding());
        assertEquals(13, result.length());
        assertEquals(1, result.segments());
    }

    /**
     * Test GSM-7 single segment boundary (160 chars).
     * Requirement 3.6
     */
    @Test
    void testGsm7SingleSegmentBoundary() {
        String text = "A".repeat(160);
        SmsSegmentCalculator.Result result = calculator.analyze(text);
        
        assertEquals(SmsEncoding.GSM7, result.encoding());
        assertEquals(160, result.length());
        assertEquals(1, result.segments());
    }

    /**
     * Test GSM-7 multi-segment boundary (161+ chars).
     * Requirement 3.7
     */
    @Test
    void testGsm7MultiSegmentBoundary() {
        String text = "A".repeat(161);
        SmsSegmentCalculator.Result result = calculator.analyze(text);
        
        assertEquals(SmsEncoding.GSM7, result.encoding());
        assertEquals(161, result.length());
        assertEquals(2, result.segments()); // ceil(161/153) = 2
    }

    /**
     * Test UCS-2 single segment boundary (70 chars).
     * Requirement 3.8
     */
    @Test
    void testUcs2SingleSegmentBoundary() {
        String text = "😀".repeat(35); // Each emoji is 2 code units = 70 total
        SmsSegmentCalculator.Result result = calculator.analyze(text);
        
        assertEquals(SmsEncoding.UCS2, result.encoding());
        assertEquals(70, result.length());
        assertEquals(1, result.segments());
    }

    /**
     * Test UCS-2 multi-segment boundary (71+ chars).
     * Requirement 3.9
     */
    @Test
    void testUcs2MultiSegmentBoundary() {
        String text = "😀".repeat(36); // Emoji forces UCS-2, each emoji is 2 UTF-16 code units = 72 units
        SmsSegmentCalculator.Result result = calculator.analyze(text);
        
        assertEquals(SmsEncoding.UCS2, result.encoding());
        assertEquals(72, result.length()); // 36 emoji * 2 UTF-16 code units each = 72
        assertEquals(2, result.segments()); // ceil(72/67) = 2
    }

    /**
     * Test mixed GSM-7 basic and extension characters.
     * Requirements 3.3, 3.4
     */
    @Test
    void testMixedGsm7Characters() {
        // "Hello [World]" - brackets are extension chars (2 units each)
        SmsSegmentCalculator.Result result = calculator.analyze("Hello [World]");
        
        assertEquals(SmsEncoding.GSM7, result.encoding());
        assertEquals(15, result.length()); // 11 basic + 2*2 extension = 15
        assertEquals(1, result.segments());
    }

    /**
     * Test deterministic behavior - same input produces same output.
     * Requirement 3.13
     */
    @Test
    void testDeterministicBehavior() {
        String text = "Test message with €uro";
        
        SmsSegmentCalculator.Result result1 = calculator.analyze(text);
        SmsSegmentCalculator.Result result2 = calculator.analyze(text);
        
        assertEquals(result1.encoding(), result2.encoding());
        assertEquals(result1.length(), result2.length());
        assertEquals(result1.segments(), result2.segments());
    }
}
