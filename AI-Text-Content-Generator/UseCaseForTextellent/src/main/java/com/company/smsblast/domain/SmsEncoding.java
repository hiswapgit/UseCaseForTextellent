package com.company.smsblast.domain;

/**
 * Enumeration of SMS encoding types.
 * Determines character capacity and segment calculation rules.
 * 
 * GSM-7: 7-bit encoding supporting basic Latin alphabet (160 chars single, 153 chars concatenated)
 * UCS-2: Unicode encoding supporting all languages and emoji (70 chars single, 67 chars concatenated)
 * 
 * Requirements: 3.1, 3.2
 */
public enum SmsEncoding {
    /**
     * GSM-7 encoding (7-bit)
     * Single segment: 160 characters
     * Concatenated segments: 153 characters per segment
     */
    GSM7("GSM-7"),
    
    /**
     * UCS-2 encoding (Unicode/UTF-16)
     * Single segment: 70 characters
     * Concatenated segments: 67 characters per segment
     */
    UCS2("Unicode");
    
    private final String displayName;
    
    /**
     * Constructs an SmsEncoding with the specified display name.
     * 
     * @param displayName the human-readable name for display purposes
     */
    SmsEncoding(String displayName) {
        this.displayName = displayName;
    }
    
    /**
     * Gets the human-readable display name for this encoding.
     * 
     * @return the display name (e.g., "GSM-7" or "Unicode")
     */
    public String getDisplayName() {
        return displayName;
    }
    
    /**
     * Returns the display name for string representation.
     * 
     * @return the display name
     */
    @Override
    public String toString() {
        return displayName;
    }
}
