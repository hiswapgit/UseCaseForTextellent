package com.company.smsblast.config;

import com.company.smsblast.dto.ErrorResponse;
import com.company.smsblast.exception.LlmTimeoutException;
import com.company.smsblast.exception.LlmUpstreamException;
import com.company.smsblast.exception.RateLimitExceededException;
import com.company.smsblast.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.UUID;

/**
 * Global exception handler for consistent error responses.
 * <p>
 * Requirements: 9.5, 9.6, 10.8, 16.3, 16.7, 20.1, 20.2, 20.3
 * </p>
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handle validation errors from @Valid annotations.
     * Returns HTTP 400 VALIDATION_ERROR.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
        String requestId = UUID.randomUUID().toString();
        
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("Validation failed");
        
        log.warn("Validation error (requestId={}): {}", requestId, message);
        
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("VALIDATION_ERROR", message, requestId));
    }

    /**
     * Handle custom validation exceptions.
     * Returns HTTP 400 VALIDATION_ERROR.
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleCustomValidationException(ValidationException ex) {
        String requestId = UUID.randomUUID().toString();
        
        log.warn("Validation error (requestId={}): {}", requestId, ex.getMessage());
        
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("VALIDATION_ERROR", ex.getMessage(), requestId));
    }

    /**
     * Handle LLM timeout exceptions.
     * Returns HTTP 504 LLM_TIMEOUT.
     */
    @ExceptionHandler(LlmTimeoutException.class)
    public ResponseEntity<ErrorResponse> handleLlmTimeoutException(LlmTimeoutException ex) {
        String requestId = UUID.randomUUID().toString();
        
        log.error("LLM timeout (requestId={}): {}", requestId, ex.getMessage());
        
        return ResponseEntity
                .status(HttpStatus.GATEWAY_TIMEOUT)
                .body(new ErrorResponse("LLM_TIMEOUT", 
                        "The AI service took too long to respond. Please try again.", requestId));
    }

    /**
     * Handle LLM upstream errors.
     * Returns HTTP 502 LLM_UPSTREAM_ERROR.
     */
    @ExceptionHandler(LlmUpstreamException.class)
    public ResponseEntity<ErrorResponse> handleLlmUpstreamException(LlmUpstreamException ex) {
        String requestId = UUID.randomUUID().toString();
        
        log.error("LLM upstream error (requestId={}): {}", requestId, ex.getMessage(), ex);
        
        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(new ErrorResponse("LLM_UPSTREAM_ERROR", 
                        "The AI service encountered an error. Please try again.", requestId));
    }

    /**
     * Handle rate limit exceeded exceptions.
     * Returns HTTP 429 RATE_LIMITED with Retry-After header.
     */
    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleRateLimitException(RateLimitExceededException ex) {
        String requestId = UUID.randomUUID().toString();
        
        log.warn("Rate limit exceeded (requestId={}): {}", requestId, ex.getMessage());
        
        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(ex.getRetryAfterSeconds()))
                .body(new ErrorResponse("RATE_LIMITED", 
                        "Too many requests. Please wait " + ex.getRetryAfterSeconds() + " seconds.", requestId));
    }

    /**
     * Handle all other unexpected exceptions.
     * Returns HTTP 500 INTERNAL_ERROR.
     * Never exposes stack traces to clients.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        String requestId = UUID.randomUUID().toString();
        
        // Suppress harmless favicon.ico warnings from browsers
        if (ex.getMessage() != null && ex.getMessage().contains("favicon.ico")) {
            log.debug("Browser requested favicon.ico (not found, ignoring)");
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("NOT_FOUND", "Resource not found", requestId));
        }
        
        log.error("Unexpected error (requestId={}): {}", requestId, ex.getMessage(), ex);
        
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("INTERNAL_ERROR", 
                        "An unexpected error occurred. Please try again later.", requestId));
    }
}
