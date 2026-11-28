package com.company.smsblast.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Filter to validate API Key authentication for protected endpoints.
 * 
 * This filter checks for the X-API-Key header and validates it against
 * the configured API key. If the key is missing or invalid, the request
 * is rejected with a 401 Unauthorized response.
 * 
 * Public endpoints (landing page, static resources) are allowed without authentication.
 */
@Component
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {
    
    private static final Logger log = LoggerFactory.getLogger(ApiKeyAuthenticationFilter.class);
    
    @Value("${api.key.enabled:true}")
    private boolean apiKeyEnabled;
    
    @Value("${api.key.value}")
    private String validApiKey;
    
    @Value("${api.key.header-name:X-API-Key}")
    private String apiKeyHeaderName;
    
    private final ObjectMapper objectMapper;
    
    public ApiKeyAuthenticationFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }
    
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        
        String requestPath = request.getRequestURI();
        
        // Skip authentication for public endpoints
        if (isPublicEndpoint(requestPath)) {
            filterChain.doFilter(request, response);
            return;
        }
        
        // Skip if API key authentication is disabled
        if (!apiKeyEnabled) {
            log.debug("API Key authentication is disabled");
            filterChain.doFilter(request, response);
            return;
        }
        
        // Extract API key from header
        String providedApiKey = request.getHeader(apiKeyHeaderName);
        
        // Check if API key is present
        if (providedApiKey == null || providedApiKey.trim().isEmpty()) {
            log.warn("API request without API key: {} from IP: {}", requestPath, request.getRemoteAddr());
            sendUnauthorizedResponse(response, "Missing API key. Include '" + apiKeyHeaderName + "' header.");
            return;
        }
        
        // Validate API key
        if (!isValidApiKey(providedApiKey)) {
            log.warn("Invalid API key attempt for {} from IP: {}", requestPath, request.getRemoteAddr());
            sendUnauthorizedResponse(response, "Invalid API key.");
            return;
        }
        
        // API key is valid - proceed with request
        log.debug("Valid API key for request: {}", requestPath);
        filterChain.doFilter(request, response);
    }
    
    /**
     * Check if the request path is a public endpoint that doesn't require authentication.
     */
    private boolean isPublicEndpoint(String path) {
        return path.equals("/") ||
               path.equals("/index.html") ||
               path.endsWith(".css") ||
               path.endsWith(".js") ||
               path.endsWith(".png") ||
               path.endsWith(".jpg") ||
               path.endsWith(".ico") ||
               path.startsWith("/actuator/health") ||
               path.startsWith("/actuator/info");
    }
    
    /**
     * Validate the provided API key against the configured valid key.
     * Uses constant-time comparison to prevent timing attacks.
     */
    private boolean isValidApiKey(String providedKey) {
        if (providedKey == null || validApiKey == null) {
            log.debug("API key validation failed: providedKey={}, validApiKey={}", 
                     providedKey != null ? "present" : "null", 
                     validApiKey != null ? "present" : "null");
            return false;
        }
        
        // Log first 10 chars for debugging (safe for logs)
        log.debug("Comparing API keys - Provided: {}... | Expected: {}...", 
                 providedKey.substring(0, Math.min(10, providedKey.length())),
                 validApiKey.substring(0, Math.min(10, validApiKey.length())));
        
        // Constant-time comparison to prevent timing attacks
        boolean isValid = MessageDigestEquals(providedKey, validApiKey);
        log.debug("API key comparison result: {}", isValid);
        return isValid;
    }
    
    /**
     * Constant-time string comparison to prevent timing attacks.
     */
    private boolean MessageDigestEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
    
    /**
     * Send a 401 Unauthorized response with error details.
     */
    private void sendUnauthorizedResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", "UNAUTHORIZED");
        errorResponse.put("message", message);
        errorResponse.put("status", 401);
        errorResponse.put("timestamp", System.currentTimeMillis());
        
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }
}
