package com.company.smsblast.util;

/**
 * Utility class for text normalization with emoji handling and Unicode punctuation replacement.
 * 
 * This class provides static methods to sanitize text by removing emoji characters,
 * replacing Unicode punctuation with ASCII equivalents, and enforcing character limits.
 * 
 * Requirements: 4.1-4.9
 */
public class EmojiSanitizer {
    
    /**
     * Regular expression pattern for matching emoji characters.
     * This pattern covers:
     * - \p{So}: Other symbols (including most standard emoji)
     * - \p{Sk}: Modifier symbols
     * - [\u2600-\u26FF]: Miscellaneous Symbols (weather, zodiac, etc.)
     * - [\u2700-\u27BF]: Dingbats
     * - [\uD83C-\uDBFF][\uDC00-\uDFFF]+: Emoji encoded in surrogate pairs
     */
    private static final String EMOJI_REGEX = "\\p{So}|\\p{Sk}|[\\u2600-\\u26FF]|[\\u2700-\\u27BF]|[\\uD83C-\\uDBFF][\\uDC00-\\uDFFF]+";
    
    /**
     * Maximum character limit for normalized text (safety ceiling).
     * Requirement 4.9: Enforce 5000 character truncation
     */
    private static final int SAFETY_CEILING = 5000;
    
    // Private constructor to prevent instantiation
    private EmojiSanitizer() {
        throw new AssertionError("Utility class should not be instantiated");
    }
    
    /**
     * Remove all emoji characters from the input text.
     * 
     * This method uses Unicode regex patterns to identify and remove emoji characters,
     * including those encoded using surrogate pairs.
     * 
     * Requirement 4.3: Emoji removed when disabled
     * 
     * @param text the text to process (may be null or empty)
     * @return text with all emoji characters removed, or empty string if input is null
     */
    public static String removeEmoji(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return text.replaceAll(EMOJI_REGEX, "");
    }
    
    /**
     * Replace Unicode punctuation characters with their ASCII equivalents.
     * 
     * This method replaces smart quotes, em/en dashes, and ellipsis with standard ASCII characters
     * to ensure compatibility with GSM-7 encoding.
     * 
     * Requirements:
     * - 4.4: Replace U+2018, U+2019 with ASCII apostrophe
     * - 4.5: Replace U+201C, U+201D with ASCII double quote
     * - 4.6: Replace U+2013, U+2014 with ASCII hyphen
     * - 4.7: Replace U+2026 with three ASCII periods
     * 
     * @param text the text to process (may be null or empty)
     * @return text with Unicode punctuation replaced with ASCII equivalents, or empty string if input is null
     */
    public static String replaceUnicodePunctuation(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        
        String result = text;
        
        // Replace smart quotes with ASCII equivalents
        result = result.replace('\u2018', '\'');  // LEFT SINGLE QUOTATION MARK → apostrophe
        result = result.replace('\u2019', '\'');  // RIGHT SINGLE QUOTATION MARK → apostrophe
        result = result.replace('\u201C', '"');   // LEFT DOUBLE QUOTATION MARK → double quote
        result = result.replace('\u201D', '"');   // RIGHT DOUBLE QUOTATION MARK → double quote
        
        // Replace dashes with ASCII hyphen
        result = result.replace('\u2013', '-');   // EN DASH → hyphen
        result = result.replace('\u2014', '-');   // EM DASH → hyphen
        
        // Replace ellipsis with three periods
        result = result.replace("\u2026", "...");  // HORIZONTAL ELLIPSIS → ...
        
        return result;
    }
    
    /**
     * Normalize text by trimming whitespace and conditionally removing emoji and Unicode punctuation.
     * 
     * This is the main normalization method that:
     * 1. Trims leading and trailing whitespace
     * 2. Conditionally removes emoji (when includeEmoji is false)
     * 3. Conditionally replaces Unicode punctuation with ASCII equivalents (when includeEmoji is false)
     * 4. Enforces a 5000 character safety ceiling with truncation
     * 
     * Requirements:
     * - 4.1: Emoji preserved when enabled
     * - 4.2: Unicode punctuation preserved when enabled
     * - 4.3: Emoji removed when disabled
     * - 4.4-4.7: Unicode punctuation replacement rules
     * - 4.8: Whitespace trimming
     * - 4.9: 5000 character truncation
     * 
     * @param text the text to normalize (may be null)
     * @param includeEmoji if true, preserve emoji and Unicode punctuation; if false, remove/replace them
     * @return normalized text, never null, never exceeds 5000 characters
     */
    public static String normalize(String text, boolean includeEmoji) {
        if (text == null) {
            return "";
        }
        
        // Step 1: Trim whitespace (Requirement 4.8)
        String result = text.trim();
        
        // Step 2: Handle emoji and Unicode punctuation based on configuration
        if (!includeEmoji) {
            // Remove emoji (Requirement 4.3)
            result = removeEmoji(result);
            
            // Replace Unicode punctuation with ASCII equivalents (Requirements 4.4-4.7)
            result = replaceUnicodePunctuation(result);
        }
        // If includeEmoji is true, preserve emoji and Unicode punctuation (Requirements 4.1, 4.2)
        
        // Step 3: Enforce 5000 character safety ceiling (Requirement 4.9)
        if (result.length() > SAFETY_CEILING) {
            // Use codePointCount to properly handle multi-byte characters
            int codePointCount = result.codePointCount(0, result.length());
            if (codePointCount > SAFETY_CEILING) {
                // Truncate to 5000 code points
                int endIndex = result.offsetByCodePoints(0, SAFETY_CEILING);
                result = result.substring(0, endIndex);
            }
        }
        
        return result;
    }
}
