package com.company.smsblast.dto;

import com.company.smsblast.domain.CampaignType;
import com.company.smsblast.domain.Tone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for AI-powered SMS content generation.
 * <p>
 * This record encapsulates all parameters required to generate SMS content variants,
 * including campaign configuration, tone selection, segment limits, emoji preferences,
 * and the user's natural language prompt describing their campaign intent.
 * </p>
 * <p>
 * The {@link #limit()} and {@link #emoji()} methods provide null-coalescing behavior,
 * defaulting to {@code true} when the corresponding Boolean fields are {@code null}.
 * This allows for clean API usage where clients can omit these fields to get sensible defaults.
 * </p>
 *
 * @param campaignType  The type of campaign being created (e.g., PROMOTIONAL, REMINDER).
 *                      Must not be null.
 * @param tone          The desired tone for the generated content (e.g., FRIENDLY, PROFESSIONAL).
 *                      Must not be null.
 * @param limitSegments Whether to enforce SMS segment limits (9 segments/1600 chars max).
 *                      Defaults to {@code true} via {@link #limit()} if null.
 * @param includeEmoji  Whether generated content may include emoji characters.
 *                      Defaults to {@code true} via {@link #emoji()} if null.
 * @param prompt        Natural language description of the campaign from the user.
 *                      Must be 5-500 characters after trimming. This is the user's brief
 *                      that the AI will use to generate content variants.
 */
public record GenerateRequest(
    @NotNull(message = "Campaign type is required")
    CampaignType campaignType,
    
    @NotNull(message = "Tone is required")
    Tone tone,
    
    Boolean limitSegments,
    
    Boolean includeEmoji,
    
    @NotBlank(message = "Prompt is required")
    @Size(min = 5, max = 500, message = "Prompt must be 5-500 characters")
    String prompt
) {
    /**
     * Returns whether segment limits should be enforced.
     * <p>
     * This method coalesces {@code null} to {@code true}, ensuring a default
     * behavior of enforcing the 9-segment (1600 character) SMS limit unless
     * explicitly disabled by the client.
     * </p>
     *
     * @return {@code true} if segment limits should be enforced (default),
     *         {@code false} if unlimited segments are allowed
     */
    public boolean limit() {
        return limitSegments == null || limitSegments;
    }
    
    /**
     * Returns whether emoji should be included in generated content.
     * <p>
     * This method coalesces {@code null} to {@code true}, ensuring a default
     * behavior of allowing emoji in generated variants unless explicitly
     * disabled by the client. When {@code false}, the service will strip
     * emoji and normalize Unicode punctuation to GSM-7 compatible characters.
     * </p>
     *
     * @return {@code true} if emoji are allowed in generated content (default),
     *         {@code false} if emoji should be stripped
     */
    public boolean emoji() {
        return includeEmoji == null || includeEmoji;
    }
}
