package com.company.smsblast.service;

import com.company.smsblast.dto.GenerateRequest;
import com.company.smsblast.dto.GenerateResponse;
import com.company.smsblast.dto.Variant;
import com.company.smsblast.exception.LlmTimeoutException;
import com.company.smsblast.exception.LlmUpstreamException;
import com.company.smsblast.util.EmojiSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
// Removed: import java.util.concurrent.TimeoutException; (not thrown by Spring AI)

/**
 * Core orchestration service for AI-powered SMS content generation.
 * <p>
 * This service coordinates the complete workflow for generating SMS content variants:
 * <ol>
 *   <li>Generate unique request identifier for tracing</li>
 *   <li>Calculate maximum character limits based on encoding and segment settings</li>
 *   <li>Build system and user prompts using {@link PromptBuilder}</li>
 *   <li>Call LLM via Spring AI {@link ChatClient} with retry logic</li>
 *   <li>Parse and validate LLM response using {@link ResponseParser}</li>
 *   <li>Normalize text based on emoji settings using {@link EmojiSanitizer}</li>
 *   <li>Analyze SMS encoding and segments using {@link SmsSegmentCalculator}</li>
 *   <li>Validate against segment limits and add warnings as needed</li>
 *   <li>Enforce 5000-character safety ceiling</li>
 *   <li>Return {@link GenerateResponse} with exactly 3 variants</li>
 * </ol>
 * </p>
 * <p>
 * The service implements intelligent retry logic:
 * <ul>
 *   <li>Retry once on HTTP errors with exponential backoff</li>
 *   <li>Retry once if fewer than 3 variants are returned</li>
 *   <li>No retry on timeout exceptions (fail fast)</li>
 *   <li>Throw {@link LlmUpstreamException} after all retries exhausted</li>
 * </ul>
 * </p>
 * <p>
 * LLM calls use:
 * <ul>
 *   <li>Temperature: 0.8 for creative variation (Requirement 6.4)</li>
 *   <li>Max tokens: 1500 for response length (Requirement 6.5)</li>
 *   <li>Read timeout: 20 seconds (Requirement 6.6)</li>
 * </ul>
 * </p>
 * 
 * Requirements: 1.1-1.8, 6.4, 6.5, 6.6, 9.1-9.4, 9.7
 */
@Service
public class ContentGenerationService {
    
    private static final Logger log = LoggerFactory.getLogger(ContentGenerationService.class);
    
    /**
     * Hard safety ceiling for unlimited mode to prevent abuse and resource exhaustion.
     * Requirement 1.6, 12.5
     */
    private static final int SAFETY_CEILING = 5000;
    
    /**
     * Maximum number of SMS segments allowed when segment limit is enabled.
     * Requirement 12.1
     */
    private static final int MAX_SEGMENTS = 9;
    
    /**
     * Maximum character count allowed when segment limit is enabled.
     * Requirement 12.2
     */
    private static final int MAX_CHARS_LIMITED = 1600;
    
    /**
     * Temperature setting for LLM calls to balance creativity and consistency.
     * Requirement 6.4
     */
    private static final double TEMPERATURE = 0.8;
    
    /**
     * Maximum tokens for LLM response generation.
     * Requirement 6.5
     */
    private static final int MAX_TOKENS = 1500;
    
    /**
     * Maximum retry attempts for LLM calls (1 retry = 2 total attempts).
     * Requirement 9.2, 9.3
     */
    private static final int MAX_RETRIES = 1;
    
    private final ChatClient chatClient;
    private final PromptBuilder promptBuilder;
    private final ResponseParser responseParser;
    private final SmsSegmentCalculator smsSegmentCalculator;
    private final ValidationService validationService;
    private final OutputGuardrails outputGuardrails;
    
    /**
     * Constructs ContentGenerationService with required dependencies.
     *
     * @param chatClient           Spring AI ChatClient for LLM integration
     * @param promptBuilder        Builder for system and user prompts
     * @param responseParser       Parser for LLM JSON responses
     * @param smsSegmentCalculator Calculator for SMS encoding and segments
     * @param validationService    Service for business rule validation
     * @param outputGuardrails     Output validation guardrails
     */
    public ContentGenerationService(
            ChatClient chatClient,
            PromptBuilder promptBuilder,
            ResponseParser responseParser,
            SmsSegmentCalculator smsSegmentCalculator,
            ValidationService validationService,
            OutputGuardrails outputGuardrails) {
        this.chatClient = chatClient;
        this.promptBuilder = promptBuilder;
        this.responseParser = responseParser;
        this.smsSegmentCalculator = smsSegmentCalculator;
        this.validationService = validationService;
        this.outputGuardrails = outputGuardrails;
    }
    
    /**
     * Generate 3 SMS content variants based on campaign parameters.
     * <p>
     * **SEMANTIC CACHING ENABLED:** Similar prompts return cached results!
     * <p>
     * This method is cached using semantic key generation, meaning:
     * - Similar prompts share cached results (70%+ cost savings)
     * - Cache key is based on normalized prompt keywords + campaign params
     * - Cache expires after 1 hour
     * - Maximum 1000 entries stored in memory
     * </p>
     * <p>
     * Example Cache Hits:
     * <ul>
     *   <li>"50% off sale ends today" and "50% discount sale ending today"</li>
     *   <li>"Flash sale - limited time" and "Limited time flash sale"</li>
     *   <li>"New product launch tomorrow" and "Launching new product tomorrow"</li>
     * </ul>
     * </p>
     * <p>
     * This method orchestrates the complete content generation workflow:
     * <ol>
     *   <li>Check semantic cache for similar previous requests</li>
     *   <li>If cache miss: Generate unique request ID for tracing</li>
     *   <li>Build prompts with campaign-specific instructions</li>
     *   <li>Call LLM with retry logic</li>
     *   <li>Parse and validate response</li>
     *   <li>Normalize and analyze each variant</li>
     *   <li>Validate segment limits and add warnings</li>
     *   <li>Cache result for future similar requests</li>
     *   <li>Return response with 3 variants</li>
     * </ol>
     * </p>
     * <p>
     * Algorithm (from Design Document):
     * <pre>
     * generate(request):
     *   requestId = UUID
     *   raw = llm.complete(system, user)
     *   variants = parse(raw)
     *   if variants.size != 3 or any blank -> retry once -> else throw LlmUpstreamException
     *   for each variant:
     *       text = normalize(text, req.emoji())
     *       r = calculator.analyse(text)
     *       if req.limit() and exceeds(r, text): add warning
     *   return response with metadata
     * </pre>
     * </p>
     *
     * @param request validated generation request with campaign config and prompt
     * @return response with exactly 3 variants, each with text and metadata (cached if similar request seen before)
     * @throws LlmTimeoutException    if LLM call exceeds timeout (Requirement 9.1)
     * @throws LlmUpstreamException   if LLM returns invalid response after retry (Requirement 9.4)
     */
    @Cacheable(value = "semantic-prompts", keyGenerator = "semanticCacheKeyGenerator")
    public GenerateResponse generate(GenerateRequest request) {
        // Step 1: Generate unique request identifier (Requirement 1.8)
        String requestId = UUID.randomUUID().toString();
        log.info("Starting content generation with requestId={} [CACHE MISS - Calling LLM]", requestId);
        
        // Step 1a: Validate prompt relevance before processing
        validationService.validatePromptRelevance(request.prompt());
        
        // Step 2: Calculate maximum character limit for prompt instructions
        int maxChars = promptBuilder.calculateMaxChars(request.limit(), request.emoji());
        
        // Step 3: Build system and user prompts
        String systemPrompt = promptBuilder.buildSystemPrompt(request, maxChars);
        String userPrompt = promptBuilder.buildUserPrompt(request);
        
        // Step 4: Call LLM with retry logic
        String rawResponse = callLlmWithRetry(systemPrompt, userPrompt, requestId);
        
        // Step 5: Parse and validate response (must have exactly 3 variants)
        List<String> variantTexts = responseParser.parseVariants(rawResponse);
        if (variantTexts.size() != 3) {
            throw new LlmUpstreamException("Expected 3 variants but got " + variantTexts.size());
        }
        
        // Step 6: Process each variant with normalization, analysis, and validation
        List<Variant> variants = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        
        for (int i = 0; i < 3; i++) {
            int variantId = i + 1;
            String rawText = variantTexts.get(i);
            
            // Step 6a: Normalize text based on emoji setting (Requirement 4.3-4.9)
            String normalizedText = EmojiSanitizer.normalize(rawText, request.emoji());
            
            // Step 6b: Analyze SMS encoding and calculate segments (Requirement 3.1-3.13)
            SmsSegmentCalculator.Result analysisResult = smsSegmentCalculator.analyze(normalizedText);
            
            // Step 6c: Validate against segment limits when enabled (Requirement 12.1-12.3)
            if (request.limit() && exceedsLimit(analysisResult, normalizedText)) {
                String warning = String.format(
                    "Variant %d exceeded segment limit (%d segments, %d chars)",
                    variantId,
                    analysisResult.segments(),
                    analysisResult.length()
                );
                warnings.add(warning);
                log.warn("requestId={}: {}", requestId, warning);
            }
            
            // Step 6d: Enforce hard safety ceiling (Requirement 1.6, 12.5, 12.7)
            if (normalizedText.codePointCount(0, normalizedText.length()) > SAFETY_CEILING) {
                throw new LlmUpstreamException(
                    String.format("Variant %d exceeded safety ceiling of %d characters", variantId, SAFETY_CEILING)
                );
            }
            
            // Step 6e: Create variant DTO (Requirement 11.1-11.7)
            Variant variant = new Variant(
                variantId,
                normalizedText,
                analysisResult.length(),
                analysisResult.segments(),
                analysisResult.encoding()
            );
            variants.add(variant);
        }
        
        // Step 7: Validate all variants with output guardrails (brand safety, compliance)
        outputGuardrails.validateAllVariants(variants);
        
        // Step 8: Build and return response (Requirement 1.1-1.3)
        GenerateResponse response = new GenerateResponse(
            requestId,
            request.limit(),
            variants,
            warnings
        );
        
        log.info("requestId={}: Successfully generated {} variants with {} warnings",
            requestId, variants.size(), warnings.size());
        
        return response;
    }
    
    /**
     * Call LLM with retry logic for transient failures.
     * <p>
     * This method implements the retry algorithm from the design document:
     * <ul>
     *   <li>Attempt LLM call with configured temperature and max tokens</li>
     *   <li>Parse response to validate 3 non-blank variants</li>
     *   <li>Retry once on HTTP errors or insufficient variants (Requirement 9.2, 9.3)</li>
     *   <li>No retry on timeout exceptions (Requirement 9.1)</li>
     *   <li>Throw LlmUpstreamException after all retries exhausted (Requirement 9.4, 9.7)</li>
     * </ul>
     * </p>
     * <p>
     * LLM Configuration:
     * <ul>
     *   <li>Temperature: 0.8 for creative variation (Requirement 6.4)</li>
     *   <li>Max tokens: 1500 for adequate response length (Requirement 6.5)</li>
     *   <li>Timeout: 20 seconds read timeout (Requirement 6.6)</li>
     * </ul>
     * </p>
     *
     * @param systemPrompt system prompt with generation rules
     * @param userPrompt   user prompt with wrapped brief
     * @param requestId    request identifier for logging
     * @return raw LLM response text that parses to exactly 3 variants
     * @throws LlmTimeoutException  if LLM call times out (no retry)
     * @throws LlmUpstreamException if all retry attempts fail
     */
    private String callLlmWithRetry(String systemPrompt, String userPrompt, String requestId) {
        int attempt = 0;
        Exception lastException = null;
        
        while (attempt <= MAX_RETRIES) {
            attempt++;
            
            try {
                log.debug("requestId={}: Calling LLM (attempt {} of {})", requestId, attempt, MAX_RETRIES + 1);
                
                // Call Spring AI ChatClient with configured options
                // Requirements 6.4, 6.5: Temperature 0.8, Max tokens 1500
                // Note: Temperature and max tokens are configured in application.yml
                // under spring.ai.anthropic.chat.options or spring.ai.openai.chat.options
                String rawResponse = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .content();
                
                // Validate response is not null or blank
                if (rawResponse == null || rawResponse.isBlank()) {
                    throw new LlmUpstreamException("LLM returned null or blank response");
                }
                
                // Attempt to parse response to validate it contains 3 variants
                List<String> variants = responseParser.parseVariants(rawResponse);
                
                // Check if we got exactly 3 non-blank variants
                if (variants.size() == 3 && allNonBlank(variants)) {
                    log.debug("requestId={}: LLM call succeeded on attempt {}", requestId, attempt);
                    return rawResponse;  // Success
                } else {
                    // Insufficient variants - retry if attempts remain (Requirement 9.3)
                    if (attempt <= MAX_RETRIES) {
                        log.warn("requestId={}: Insufficient variants (got {}), retrying...", requestId, variants.size());
                        continue;
                    } else {
                        throw new LlmUpstreamException(
                            String.format("LLM returned insufficient variants (%d) after %d attempts", variants.size(), attempt)
                        );
                    }
                }
                
            } catch (LlmUpstreamException e) {
                // Parse errors or validation failures
                lastException = e;
                if (attempt <= MAX_RETRIES) {
                    log.warn("requestId={}: LLM call failed on attempt {}, retrying... Error: {}",
                        requestId, attempt, e.getMessage());
                    // Exponential backoff before retry
                    try {
                        Thread.sleep((long) Math.pow(2, attempt) * 100);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new LlmUpstreamException("Retry interrupted", ie);
                    }
                    continue;
                } else {
                    // All retries exhausted
                    break;
                }
                
            } catch (Exception e) {
                // Check for timeout-related exceptions (Requirement 9.1)
                if (isTimeoutException(e)) {
                    log.error("requestId={}: LLM call timed out on attempt {}", requestId, attempt, e);
                    throw new LlmTimeoutException("LLM call exceeded timeout", e);
                }
                
                // HTTP errors or other exceptions: retry once (Requirement 9.2)
                lastException = e;
                if (attempt <= MAX_RETRIES) {
                    log.warn("requestId={}: LLM call failed on attempt {}, retrying... Error: {}",
                        requestId, attempt, e.getMessage());
                    // Exponential backoff before retry
                    try {
                        Thread.sleep((long) Math.pow(2, attempt) * 100);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new LlmUpstreamException("Retry interrupted", ie);
                    }
                    continue;
                } else {
                    // All retries exhausted
                    break;
                }
            }
        }
        
        // All retry attempts exhausted (Requirement 9.4, 9.7)
        log.error("requestId={}: All LLM retry attempts exhausted after {} attempts", requestId, attempt);
        throw new LlmUpstreamException(
            String.format("Failed to generate valid response after %d attempts", attempt),
            lastException
        );
    }
    
    /**
     * Check if all strings in the list are non-blank.
     *
     * @param strings list of strings to check
     * @return true if all strings are non-null and non-blank
     */
    private boolean allNonBlank(List<String> strings) {
        return strings.stream().allMatch(s -> s != null && !s.isBlank());
    }
    
    /**
     * Check if a variant exceeds segment limits.
     * <p>
     * A variant exceeds limits if:
     * <ul>
     *   <li>Segments > 9 (Requirement 12.1)</li>
     *   <li>Character count > 1600 (Requirement 12.2)</li>
     * </ul>
     * </p>
     *
     * @param result segment analysis result
     * @param text   normalized message text
     * @return true if variant exceeds limits
     */
    private boolean exceedsLimit(SmsSegmentCalculator.Result result, String text) {
        // Check segment limit (Requirement 12.1)
        if (result.segments() > MAX_SEGMENTS) {
            return true;
        }
        
        // Check character limit (Requirement 12.2)
        if (result.length() > MAX_CHARS_LIMITED) {
            return true;
        }
        
        return false;
    }
    
    /**
     * Check if an exception is timeout-related.
     *
     * @param e the exception to check
     * @return true if the exception indicates a timeout
     */
    private boolean isTimeoutException(Exception e) {
        // Check the exception and its causes for timeout indicators
        Throwable current = e;
        while (current != null) {
            String message = current.getMessage();
            String className = current.getClass().getName();
            
            if (className.contains("Timeout") || 
                className.contains("SocketTimeout") ||
                (message != null && (message.toLowerCase().contains("timeout") || 
                                    message.toLowerCase().contains("timed out")))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
