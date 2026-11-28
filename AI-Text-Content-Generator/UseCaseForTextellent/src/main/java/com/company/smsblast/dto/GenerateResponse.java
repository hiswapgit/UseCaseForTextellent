package com.company.smsblast.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Response DTO containing AI-generated SMS content variants and metadata.
 * <p>
 * This record encapsulates the complete result of a content generation request,
 * always returning exactly 3 variants for the user to choose from. Each variant
 * includes the message text along with SMS encoding analysis (character count,
 * segment count, encoding type).
 * </p>
 * <p>
 * The {@code requestId} provides traceability for debugging and audit purposes.
 * The {@code limitApplied} flag indicates whether segment limits were enforced
 * during generation. The {@code warnings} list contains any validation issues
 * encountered (e.g., variants that exceeded segment limits and were shortened).
 * </p>
 *
 * @param requestId    Unique identifier for this generation request in UUID format.
 *                     Used for tracing, logging, and debugging. Must not be null.
 * @param limitApplied Whether the 9-segment/1600-character limit was enforced
 *                     during generation. Reflects the input {@code limitSegments}
 *                     parameter from the request.
 * @param variants     List of exactly 3 generated content variants. Each variant
 *                     includes message text and SMS encoding metadata. Must contain
 *                     exactly 3 non-null elements.
 * @param warnings     List of warning messages describing any issues encountered
 *                     during generation (e.g., "Variant 2 exceeded segment limit").
 *                     Empty list if no warnings occurred. Never null.
 */
public record GenerateResponse(
    @NotNull(message = "Request ID is required")
    String requestId,
    
    boolean limitApplied,
    
    @NotNull(message = "Variants list is required")
    @Size(min = 3, max = 3, message = "Response must contain exactly 3 variants")
    List<Variant> variants,
    
    @NotNull(message = "Warnings list is required")
    List<String> warnings
) {}
