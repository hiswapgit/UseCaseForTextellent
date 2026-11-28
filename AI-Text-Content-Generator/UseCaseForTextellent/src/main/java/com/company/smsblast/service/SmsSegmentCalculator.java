package com.company.smsblast.service;

import com.company.smsblast.domain.SmsEncoding;
import org.springframework.stereotype.Component;

/**
 * Component for analyzing SMS text and calculating segment count based on encoding.
 * Implements GSM-7 and UCS-2 encoding detection and segment calculation.
 * 
 * GSM-7 Basic characters count as 1 unit.
 * GSM-7 Extension characters count as 2 units.
 * Any character outside GSM-7 forces UCS-2 encoding.
 * 
 * Segment Limits:
 * - GSM-7: 160 chars (single), 153 chars (concatenated)
 * - UCS-2: 70 chars (single), 67 chars (concatenated)
 * 
 * Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6, 3.7, 3.8, 3.9, 3.10, 3.11, 3.12, 3.13
 */
@Component
public class SmsSegmentCalculator {
    
    /**
     * GSM-7 basic character set.
     * Each character in this set counts as 1 unit.
     * Requirements: 3.1, 3.3
     */
    private static final String GSM7_BASIC = 
        "@£$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?" +
        "¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà";
    
    /**
     * GSM-7 extension character set.
     * Each character in this set counts as 2 units (requires escape sequence).
     * Requirements: 3.2, 3.4
     */
    private static final String GSM7_EXTENSION = "^{}\\[~]|€";
    
    /**
     * Result record containing encoding type, character length, and segment count.
     * 
     * @param encoding the detected encoding (GSM7 or UCS2)
     * @param length the character count in units (GSM-7 units or UCS-2 code units)
     * @param segments the number of SMS segments required
     */
    public record Result(SmsEncoding encoding, int length, int segments) {}
    
    /**
     * Analyzes the given text and calculates SMS segments based on encoding.
     * 
     * Algorithm:
     * 1. Scan each character to detect encoding
     * 2. Count units based on character type
     * 3. Calculate segments based on encoding and unit count
     * 
     * Requirements: 3.1-3.13
     * 
     * @param text the SMS text to analyze (may be null or empty)
     * @return Result containing encoding, length, and segment count
     */
    public Result analyze(String text) {
        // Handle null or empty string - Requirement 3.10
        if (text == null || text.isEmpty()) {
            return new Result(SmsEncoding.GSM7, 0, 0);
        }
        
        // Track GSM-7 units and encoding
        int gsmUnits = 0;
        SmsEncoding encoding = SmsEncoding.GSM7;
        
        // Scan each character to detect encoding - Requirements 3.1, 3.2, 3.5, 3.11, 3.12
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            
            if (GSM7_BASIC.indexOf(ch) >= 0) {
                // Basic GSM-7 character - Requirement 3.3
                gsmUnits += 1;
            } else if (GSM7_EXTENSION.indexOf(ch) >= 0) {
                // Extension GSM-7 character (requires escape) - Requirement 3.4
                gsmUnits += 2;
            } else {
                // Character not in GSM-7, switch to UCS-2 - Requirements 3.5, 3.11, 3.12
                encoding = SmsEncoding.UCS2;
                break;
            }
        }
        
        // Calculate length and segments based on encoding
        int length;
        int segments;
        
        if (encoding == SmsEncoding.GSM7) {
            // GSM-7 encoding
            length = gsmUnits;
            segments = calculateGsm7Segments(gsmUnits);
        } else {
            // UCS-2 encoding - count UTF-16 code units (emoji as 2)
            length = text.length();  // String.length() returns UTF-16 code unit count
            segments = calculateUcs2Segments(length);
        }
        
        return new Result(encoding, length, segments);
    }
    
    /**
     * Calculates the number of segments for GSM-7 encoded text.
     * 
     * Rules:
     * - 0 units = 0 segments (Requirement 3.10)
     * - 1-160 units = 1 segment (Requirement 3.6)
     * - 161+ units = ceil(units / 153.0) (Requirement 3.7)
     * 
     * @param units the number of GSM-7 units
     * @return the number of segments required
     */
    private int calculateGsm7Segments(int units) {
        if (units == 0) {
            return 0;  // Requirement 3.10
        } else if (units <= 160) {
            return 1;  // Requirement 3.6
        } else {
            return (int) Math.ceil(units / 153.0);  // Requirement 3.7
        }
    }
    
    /**
     * Calculates the number of segments for UCS-2 encoded text.
     * 
     * Rules:
     * - 0 units = 0 segments (Requirement 3.10)
     * - 1-70 units = 1 segment (Requirement 3.8)
     * - 71+ units = ceil(units / 67.0) (Requirement 3.9)
     * 
     * @param units the number of UCS-2 code units
     * @return the number of segments required
     */
    private int calculateUcs2Segments(int units) {
        if (units == 0) {
            return 0;  // Requirement 3.10
        } else if (units <= 70) {
            return 1;  // Requirement 3.8
        } else {
            return (int) Math.ceil(units / 67.0);  // Requirement 3.9
        }
    }
}
