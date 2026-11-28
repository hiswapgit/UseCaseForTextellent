package com.company.smsblast.exception;

/**
 * Exception thrown when an LLM call exceeds the configured timeout threshold.
 * This exception indicates that the LLM provider did not respond within the allowed time window
 * (typically 20 seconds for read timeout).
 * 
 * Unlike other LLM errors, timeout exceptions are not retried as they indicate a provider
 * availability issue that is unlikely to be resolved quickly.
 * 
 * This exception maps to HTTP 504 Gateway Timeout in the REST API.
 * 
 * @see com.company.smsblast.exception.LlmUpstreamException
 */
public class LlmTimeoutException extends RuntimeException {
    
    /**
     * Constructs a new LlmTimeoutException with the specified detail message.
     * 
     * @param message the detail message explaining the timeout condition
     */
    public LlmTimeoutException(String message) {
        super(message);
    }
    
    /**
     * Constructs a new LlmTimeoutException with the specified detail message and cause.
     * 
     * @param message the detail message explaining the timeout condition
     * @param cause the underlying cause of this exception (typically a timeout exception from the HTTP client)
     */
    public LlmTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
