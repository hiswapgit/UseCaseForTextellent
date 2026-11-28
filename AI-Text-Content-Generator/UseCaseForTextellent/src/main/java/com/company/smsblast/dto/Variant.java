package com.company.smsblast.dto;

import com.company.smsblast.domain.SmsEncoding;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Represents a single AI-generated SMS content variant with encoding metadata.
 * <p>
 * Each variant contains the generated message text along with accurate SMS encoding
 * analysis. The {@code characterCount} reflects the actual character units in the
 * detected encoding (GSM-7 units for GSM7, UTF-16 code units for UCS2). The
 * {@code segments} field shows how many SMS segments would be required to send
 * this message based on carrier standards (160/153 for GSM-7, 70/67 for UCS-2).
 * </p>
 * <p>
 * Variants are numbered sequentially (1, 2, 3) and displayed to users with their
 * encoding type, allowing informed selection based on cost and compatibility considerations.
 * </p>
 *
 * @param id             Sequential variant number (1, 2, or 3) for display ordering.
 * @param text           The generated SMS message text. Must not be blank.
 * @param characterCount The number of character units in the detected encoding.
 *                       For GSM7: GSM-7 units (basic chars = 1, extension chars = 2).
 *                       For UCS2: UTF-16 code units (most chars = 1, emoji = 2).
 *                       Must be non-negative.
 * @param segments       The number of SMS segments required to send this message.
 *                       Calculated based on encoding-specific segment boundaries.
 *                       Must be non-negative.
 * @param encoding       The detected SMS encoding type (GSM7 or UCS2). Must not be null.
 *                       Any Unicode character (emoji, smart quotes, non-Latin) forces UCS2.
 */
public record Variant(
    int id,
    
    @NotBlank(message = "Variant text must not be blank")
    String text,
    
    @Min(value = 0, message = "Character count must be non-negative")
    int characterCount,
    
    @Min(value = 0, message = "Segments must be non-negative")
    int segments,
    
    @NotNull(message = "Encoding type is required")
    SmsEncoding encoding
) {}
