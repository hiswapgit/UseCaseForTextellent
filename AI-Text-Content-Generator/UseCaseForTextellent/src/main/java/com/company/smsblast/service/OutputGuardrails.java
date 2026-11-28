package com.company.smsblast.service;

import com.company.smsblast.dto.Variant;
import com.company.smsblast.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Output Guardrails for SMS Content Generation.
 * 
 * Validates generated SMS variants to ensure:
 * - No PII (personally identifiable information)
 * - No profanity or inappropriate language
 * - No competitor mentions
 * - Meets SMS marketing regulations
 * - Brand safe content
 * 
 * This provides a second layer of validation after LLM generation
 * to catch any inappropriate content that might slip through.
 */
@Component
public class OutputGuardrails {
    
    private static final Logger log = LoggerFactory.getLogger(OutputGuardrails.class);
    
    // PII patterns
    private static final Pattern PHONE_NUMBER = Pattern.compile("\\b\\d{3}[-.]?\\d{3}[-.]?\\d{4}\\b");
    private static final Pattern EMAIL = Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}\\b");
    private static final Pattern SSN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");
    private static final Pattern CREDIT_CARD = Pattern.compile("\\b\\d{4}[- ]?\\d{4}[- ]?\\d{4}[- ]?\\d{4}\\b");
    
    // Profanity and inappropriate words (basic list - expand as needed)
    private static final Set<String> PROFANITY_LIST = new HashSet<>(Arrays.asList(
        "damn", "hell", "crap", "shit", "fuck", "ass", "bitch", "bastard",
        "piss", "dick", "cock", "pussy", "cunt", "whore", "slut"
        // Add more as needed for your use case
    ));
    
    // Competitor keywords (customize for your business)
    private static final Set<String> COMPETITOR_KEYWORDS = new HashSet<>(Arrays.asList(
        "competitor1", "competitor2", "competitor3"
        // Add actual competitor names
    ));
    
    // Spam trigger words (high-risk SMS keywords)
    private static final Set<String> SPAM_TRIGGERS = new HashSet<>(Arrays.asList(
        "click here now", "act now", "limited time only", "congratulations you won",
        "claim your prize", "you have been selected", "free money", "make money fast",
        "work from home", "weight loss", "enlarge", "viagra", "casino"
    ));
    
    /**
     * Validate all generated variants for compliance and brand safety.
     * 
     * @param variants list of generated variants to validate
     * @throws ValidationException if any variant fails validation
     */
    public void validateAllVariants(List<Variant> variants) {
        for (int i = 0; i < variants.size(); i++) {
            Variant variant = variants.get(i);
            validateVariant(variant, i + 1);
        }
        log.debug("All {} variants passed output guardrails validation", variants.size());
    }
    
    /**
     * Validate a single variant.
     * 
     * @param variant variant to validate
     * @param variantNumber variant number for error messages
     * @throws ValidationException if variant fails any validation check
     */
    private void validateVariant(Variant variant, int variantNumber) {
        String text = variant.text();
        
        // Check 1: No PII
        if (containsPII(text)) {
            log.warn("Variant {} contains PII - BLOCKED", variantNumber);
            throw new ValidationException(
                "Generated content contains personally identifiable information (PII). " +
                "Please try again or contact support."
            );
        }
        
        // Check 2: No profanity
        if (containsProfanity(text)) {
            log.warn("Variant {} contains profanity - BLOCKED", variantNumber);
            throw new ValidationException(
                "Generated content contains inappropriate language. " +
                "Please try again with a different prompt."
            );
        }
        
        // Check 3: No competitor mentions
        if (mentionsCompetitor(text)) {
            log.warn("Variant {} mentions competitors - BLOCKED", variantNumber);
            throw new ValidationException(
                "Generated content mentions competitor brands. " +
                "Please try again with focus on your own products."
            );
        }
        
        // Check 4: No spam triggers
        if (containsSpamTriggers(text)) {
            log.warn("Variant {} contains spam triggers - BLOCKED", variantNumber);
            throw new ValidationException(
                "Generated content contains high-risk spam keywords. " +
                "Please use more professional language."
            );
        }
        
        // Check 5: Minimum quality - not too short
        if (text.length() < 10) {
            log.warn("Variant {} too short ({} chars) - BLOCKED", variantNumber, text.length());
            throw new ValidationException(
                "Generated content is too short. Please try with more details."
            );
        }
        
        log.debug("Variant {} passed all guardrail checks", variantNumber);
    }
    
    /**
     * Check if text contains PII (phone, email, SSN, credit card).
     */
    private boolean containsPII(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        
        // Check for phone numbers
        if (PHONE_NUMBER.matcher(text).find()) {
            log.debug("PII detected: phone number pattern");
            return true;
        }
        
        // Check for email addresses
        if (EMAIL.matcher(text).find()) {
            log.debug("PII detected: email address pattern");
            return true;
        }
        
        // Check for SSN
        if (SSN.matcher(text).find()) {
            log.debug("PII detected: SSN pattern");
            return true;
        }
        
        // Check for credit card numbers
        if (CREDIT_CARD.matcher(text).find()) {
            log.debug("PII detected: credit card pattern");
            return true;
        }
        
        return false;
    }
    
    /**
     * Check if text contains profanity.
     */
    private boolean containsProfanity(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        
        String lowerText = text.toLowerCase();
        
        for (String profanity : PROFANITY_LIST) {
            // Check for whole word matches
            if (lowerText.matches(".*\\b" + profanity + "\\b.*")) {
                log.debug("Profanity detected: {}", profanity);
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Check if text mentions competitors.
     */
    private boolean mentionsCompetitor(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        
        String lowerText = text.toLowerCase();
        
        for (String competitor : COMPETITOR_KEYWORDS) {
            if (lowerText.contains(competitor.toLowerCase())) {
                log.debug("Competitor mention detected: {}", competitor);
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Check if text contains spam trigger keywords.
     */
    private boolean containsSpamTriggers(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        
        String lowerText = text.toLowerCase();
        
        for (String trigger : SPAM_TRIGGERS) {
            if (lowerText.contains(trigger)) {
                log.debug("Spam trigger detected: {}", trigger);
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Get statistics on what guardrails are catching (for monitoring).
     */
    public GuardrailStats getStats() {
        // This would track blocked content over time
        // For now, returning empty stats
        return new GuardrailStats(0, 0, 0, 0);
    }
    
    /**
     * Statistics record for monitoring guardrail effectiveness.
     */
    public record GuardrailStats(
        int piiBlocked,
        int profanityBlocked,
        int competitorBlocked,
        int spamBlocked
    ) {}
}
