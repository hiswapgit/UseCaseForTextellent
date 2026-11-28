package com.company.smsblast.exception;

/**
 * Exception thrown when business rule validation fails during content generation.
 * This includes scenarios such as:
 * - Generated variants exceeding the segment limit (9 segments or 1600 characters)
 * - Generated variants exceeding the safety ceiling (5000 characters)
 * - Invalid configuration parameter combinations
 * - Business constraint violations
 * 
 * This exception indicates that the generated content or request parameters do not meet
 * the business rules defined for the SMS campaign system.
 * 
 * This exception maps to HTTP 400 Bad Request with error code VALIDATION_ERROR in the REST API.
 */
public class ValidationException extends RuntimeException {
    
    /**
     * Constructs a new ValidationException with the specified detail message.
     * 
     * @param message the detail message explaining the validation failure
     */
    public ValidationException(String message) {
        super(message);
    }
    
    /**
     * Constructs a new ValidationException with the specified detail message and cause.
     * 
     * @param message the detail message explaining the validation failure
     * @param cause the underlying cause of this exception
     */
    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
