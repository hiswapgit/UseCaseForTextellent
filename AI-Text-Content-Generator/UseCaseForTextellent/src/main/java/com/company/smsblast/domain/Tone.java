package com.company.smsblast.domain;

/**
 * Enumeration of communication tones for SMS message generation.
 * Influences the style and language used in generated content.
 * 
 * Requirements: 2.2
 */
public enum Tone {
    /**
     * Friendly, casual tone for approachable communication
     */
    FRIENDLY,
    
    /**
     * Professional, formal tone for business communication
     */
    PROFESSIONAL,
    
    /**
     * Energetic, enthusiastic tone for dynamic campaigns
     */
    ENERGETIC;
    
    /**
     * Returns a human-readable display name for the tone.
     * 
     * @return the display name with proper formatting
     */
    @Override
    public String toString() {
        return switch (this) {
            case FRIENDLY -> "Friendly";
            case PROFESSIONAL -> "Professional";
            case ENERGETIC -> "Energetic";
        };
    }
}
