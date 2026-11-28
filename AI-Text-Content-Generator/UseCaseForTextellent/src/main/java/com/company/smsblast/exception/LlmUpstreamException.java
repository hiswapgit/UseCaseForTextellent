package com.company.smsblast.exception;

/**
 * Exception thrown when the LLM provider returns an invalid response or fails to meet expectations.
 * This includes scenarios such as:
 * - Malformed JSON responses
 * - Incorrect number of variants (not exactly 3)
 * - Blank or null variants
 * - HTTP errors from the LLM provider after retry
 * 
 * This exception indicates an upstream problem with the LLM provider that cannot be resolved by retry.
 */
public class LlmUpstreamException extends RuntimeException {
    
    /**
     * Constructs a new LlmUpstreamException with the specified detail message.
     * 
     * @param message the detail message explaining the error condition
     */
    public LlmUpstreamException(String message) {
        super(message);
    }
    
    /**
     * Constructs a new LlmUpstreamException with the specified detail message and cause.
     * 
     * @param message the detail message explaining the error condition
     * @param cause the underlying cause of this exception
     */
    public LlmUpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
