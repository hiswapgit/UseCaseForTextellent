package com.company.smsblast.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Error response DTO for structured error reporting in the AI content generation API.
 * <p>
 * This record provides a consistent error format across all failure scenarios,
 * including validation errors, LLM provider failures, timeouts, and rate limiting.
 * The {@code code} field uses standardized error codes for client-side error handling,
 * while {@code message} provides human-readable details for display or logging.
 * </p>
 * <p>
 * The {@code requestId} correlates errors with the originating request for debugging
 * and support purposes, even when the request partially succeeded (e.g., UUID was
 * generated before the LLM call failed).
 * </p>
 * <p>
 * <strong>Standard Error Codes:</strong>
 * </p>
 * <ul>
 *   <li>{@code VALIDATION_ERROR} (HTTP 400) - Invalid request parameters</li>
 *   <li>{@code CONTENT_REJECTED} (HTTP 422) - Prompt failed moderation checks</li>
 *   <li>{@code RATE_LIMITED} (HTTP 429) - Too many requests from client</li>
 *   <li>{@code LLM_UPSTREAM_ERROR} (HTTP 502) - LLM provider failed or returned invalid response</li>
 *   <li>{@code LLM_TIMEOUT} (HTTP 504) - LLM call exceeded timeout threshold</li>
 * </ul>
 *
 * @param code      Standardized error code identifying the failure type.
 *                  Must not be blank. Used by clients for programmatic error handling.
 * @param message   Human-readable error message describing the failure.
 *                  Must not be blank. Suitable for display to end users or logging.
 * @param requestId Unique identifier correlating this error with the original request.
 *                  Must not be null. May be a UUID or a placeholder value if the
 *                  error occurred before request ID generation.
 */
public record ErrorResponse(
    @NotBlank(message = "Error code is required")
    String code,
    
    @NotBlank(message = "Error message is required")
    String message,
    
    @NotNull(message = "Request ID is required")
    String requestId
) {}
