package com.company.smsblast.domain;

/**
 * Enumeration of campaign types for SMS blast campaigns.
 * Represents the purpose or category of the marketing campaign.
 * 
 * Requirements: 2.1
 */
public enum CampaignType {
    /**
     * Promotional campaigns for marketing products or services
     */
    PROMOTIONAL,
    
    /**
     * Reminder campaigns for appointments or deadlines
     */
    REMINDER,
    
    /**
     * Special offer or discount campaigns
     */
    OFFER,
    
    /**
     * General announcement campaigns
     */
    ANNOUNCEMENT,
    
    /**
     * Event-related campaigns
     */
    EVENT,
    
    /**
     * Re-engagement campaigns to reconnect with inactive customers
     */
    RE_ENGAGEMENT,
    
    /**
     * Other campaign types not covered by specific categories
     */
    OTHER;
    
    /**
     * Returns a human-readable display name for the campaign type.
     * 
     * @return the display name with proper formatting
     */
    @Override
    public String toString() {
        return switch (this) {
            case PROMOTIONAL -> "Promotional";
            case REMINDER -> "Reminder";
            case OFFER -> "Offer";
            case ANNOUNCEMENT -> "Announcement";
            case EVENT -> "Event";
            case RE_ENGAGEMENT -> "Re-engagement";
            case OTHER -> "Other";
        };
    }
}
