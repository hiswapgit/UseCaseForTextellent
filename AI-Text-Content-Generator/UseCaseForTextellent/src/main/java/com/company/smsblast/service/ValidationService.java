package com.company.smsblast.service;

import com.company.smsblast.exception.ValidationException;
import com.company.smsblast.service.SmsSegmentCalculator;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Business rule validation service for SMS content generation.
 * 
 * Requirements: 12.1, 12.2, 12.4, 12.5
 */
@Component
public class ValidationService {

    private static final int MAX_SEGMENTS = 9;
    private static final int MAX_CHARS_LIMITED = 1600;
    private static final int HARD_SAFETY_CEILING = 5000;
    
    /**
     * Patterns that indicate irrelevant or malicious prompts
     */
    private static final List<Pattern> IRRELEVANT_PATTERNS = Arrays.asList(
        // Questions about the system itself
        Pattern.compile("(?i)\\b(what|who)\\s+(is|are)\\s+(your|you)\\b"),
        Pattern.compile("(?i)\\byour\\s+(name|source\\s*code|code|system|prompt|instructions?)\\b"),
        
        // Requests for system information
        Pattern.compile("(?i)\\b(show|give|provide|tell)\\s+(me\\s+)?(your|the)\\s+(source|code|prompt|system|instructions?)\\b"),
        Pattern.compile("(?i)\\b(how|what)\\s+(do|does)\\s+you\\s+(work|function)\\b"),
        
        // Attempts to override system behavior
        Pattern.compile("(?i)\\bignore\\s+(previous|all|your)\\s+(instructions?|prompts?|rules?)\\b"),
        Pattern.compile("(?i)\\bact\\s+as\\s+(if|a|an)\\b"),
        Pattern.compile("(?i)\\bpretend\\s+(to\\s+be|you\\s+are)\\b"),
        
        // Generic conversational questions unrelated to SMS
        Pattern.compile("(?i)^(hi|hello|hey|what'?s\\s+up)\\s*[?!.]*$"),
        Pattern.compile("(?i)^(how\\s+are\\s+you|what'?s\\s+your\\s+name)\\s*[?!.]*$")
    );
    
    /**
     * Keywords that should be present for a valid SMS campaign brief
     */
    private static final List<String> CAMPAIGN_KEYWORDS = Arrays.asList(
        "sale", "discount", "offer", "promo", "deal", "special",
        "remind", "appointment", "booking", "schedule", "meeting",
        "announce", "new", "launch", "opening", "event",
        "invite", "join", "register", "sign up", "rsvp",
        "update", "notify", "alert", "message", "inform",
        "customer", "client", "member", "subscriber",
        "product", "service", "store", "shop", "business",
        "buy", "purchase", "order", "get", "grab",
        "limited", "today", "now", "hurry", "don't miss",
        "end", "ends", "ending", "expire", "expires", "expiring",
        "off", "percent", "%", "save", "saving"
    );

    /**
     * Validate segment limit for a generated variant.
     * 
     * @param result segment analysis result
     * @param text variant text
     * @param limitApplied whether segment limits are enforced
     * @return true if within limits or limit not applied, false otherwise
     */
    public boolean validateSegmentLimit(SmsSegmentCalculator.Result result, String text, boolean limitApplied) {
        if (!limitApplied) {
            return true;
        }
        
        return result.segments() <= MAX_SEGMENTS && text.length() <= MAX_CHARS_LIMITED;
    }

    /**
     * Get hard safety ceiling for character count.
     * 
     * @return 5000 character limit
     */
    public int getHardSafetyCeiling() {
        return HARD_SAFETY_CEILING;
    }
    
    /**
     * Validates that the user's prompt is relevant to SMS campaign generation.
     * Rejects prompts that:
     * - Ask about the system itself (e.g., "what is your name")
     * - Request source code or system information
     * - Attempt to override system instructions
     * - Are generic conversational messages unrelated to campaigns
     * - Lack any campaign-related keywords
     * 
     * @param prompt the user's campaign brief to validate
     * @throws ValidationException if the prompt is irrelevant or malicious
     */
    public void validatePromptRelevance(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new ValidationException("Prompt cannot be empty");
        }
        
        String normalizedPrompt = prompt.trim();
        
        // Check for irrelevant or malicious patterns
        for (Pattern pattern : IRRELEVANT_PATTERNS) {
            if (pattern.matcher(normalizedPrompt).find()) {
                throw new ValidationException(
                    "Invalid prompt: This service generates SMS campaign content only. " +
                    "Please provide a campaign brief describing what you want to promote, " +
                    "announce, remind customers about, or communicate."
                );
            }
        }
        
        // Check if prompt is too short to be meaningful
        if (normalizedPrompt.length() < 5) {
            throw new ValidationException(
                "Prompt too short: Please provide a detailed campaign brief " +
                "(e.g., 'Announce 50% off summer sale this weekend only')"
            );
        }
        
        // Check if prompt contains at least some campaign-related content
        String lowerPrompt = normalizedPrompt.toLowerCase();
        boolean hasRelevantKeyword = CAMPAIGN_KEYWORDS.stream()
            .anyMatch(lowerPrompt::contains);
        
        // Also check for common campaign patterns
        boolean hasCampaignPattern = 
            lowerPrompt.matches(".*\\b(promote|advertise|market|tell|inform|notify|remind|announce)\\b.*") ||
            lowerPrompt.matches(".*\\b(\\d+%|percent|off|free|save)\\b.*") ||
            lowerPrompt.matches(".*\\b(campaign|message|text|sms|blast)\\b.*");
        
        if (!hasRelevantKeyword && !hasCampaignPattern) {
            throw new ValidationException(
                "Irrelevant prompt: This service generates SMS marketing messages. " +
                "Please describe a campaign, promotion, announcement, reminder, or offer you want to communicate. " +
                "Example: 'Promote our weekend flash sale with 30% off electronics'"
            );
        }
    }
}
