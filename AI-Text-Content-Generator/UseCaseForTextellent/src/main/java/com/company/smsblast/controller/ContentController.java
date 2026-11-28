package com.company.smsblast.controller;

import com.company.smsblast.dto.GenerateRequest;
import com.company.smsblast.dto.GenerateResponse;
import com.company.smsblast.service.ContentGenerationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for AI-powered SMS content generation.
 * <p>
 * This controller provides the HTTP API endpoint for generating SMS message variants
 * using AI. It delegates all business logic to {@link ContentGenerationService}
 * and serves as a thin REST layer with validation and error handling.
 * </p>
 * <p>
 * Requirements: 10.1, 10.2, 10.3, 14.1, 14.2
 * </p>
 */
@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "${cors.allowed-origin}")
public class ContentController {
    
    private static final Logger log = LoggerFactory.getLogger(ContentController.class);
    
    private final ContentGenerationService contentGenerationService;
    
    public ContentController(ContentGenerationService contentGenerationService) {
        this.contentGenerationService = contentGenerationService;
    }
    
    /**
     * Generate SMS content variants using AI.
     * <p>
     * This endpoint accepts a campaign configuration and user prompt, then returns
     * three AI-generated SMS message variants. Each variant includes metadata about
     * character count, segment count, and encoding type (GSM-7 or UCS-2).
     * </p>
     * <p>
     * Requirements:
     * - 10.1: POST endpoint at /api/v1/content/generate
     * - 10.2: Accepts GenerateRequest JSON body with validation
     * - 10.3: Returns GenerateResponse JSON with 3 variants and HTTP 200
     * - 14.1: CORS configured for frontend origin
     * - 14.2: Request validation with error responses
     * </p>
     *
     * @param request the generation request containing campaign type, tone, limits, emoji preference, and prompt
     * @return ResponseEntity containing GenerateResponse with 3 generated variants and HTTP 200
     */
    @PostMapping("/content/generate")
    public ResponseEntity<GenerateResponse> generateContent(@Valid @RequestBody GenerateRequest request) {
        log.info("Received content generation request: campaignType={}, tone={}, limitSegments={}, includeEmoji={}, promptLength={}",
            request.campaignType(), request.tone(), request.limit(), request.emoji(), request.prompt().length());
        
        GenerateResponse response = contentGenerationService.generate(request);
        
        log.info("Successfully generated content with requestId={}, variants={}, limitApplied={}",
            response.requestId(), response.variants().size(), response.limitApplied());
        
        return ResponseEntity.ok(response);
    }
}
