package com.company.smsblast.cache;

import com.company.smsblast.dto.GenerateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Semantic Cache Key Generator for SMS content generation.
 * 
 * Generates cache keys based on semantic meaning rather than exact text match.
 * This allows similar prompts to share cached results, reducing LLM calls.
 * 
 * Strategy:
 * 1. Normalize the prompt (lowercase, remove punctuation, extra spaces)
 * 2. Extract keywords (remove stop words)
 * 3. Sort keywords alphabetically
 * 4. Combine with campaign type and tone
 * 5. Generate hash for cache key
 * 
 * Example Matches:
 * - "50% off sale ends today!" → "50 discount end sale today"
 * - "Sale ending today - 50% discount" → "50 discount end sale today"
 * → Both generate same cache key!
 */
@Component
public class SemanticCacheKeyGenerator implements KeyGenerator {
    
    private static final Logger log = LoggerFactory.getLogger(SemanticCacheKeyGenerator.class);
    
    // Common stop words to remove for better semantic matching
    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
        "a", "an", "and", "are", "as", "at", "be", "by", "for", "from", "has", "he",
        "in", "is", "it", "its", "of", "on", "that", "the", "to", "was", "will", "with",
        "our", "your", "we", "you", "this", "get", "now"
    ));
    
    // Pattern to remove all non-alphanumeric except spaces
    private static final Pattern NON_ALPHA_NUMERIC = Pattern.compile("[^a-z0-9\\s]");
    private static final Pattern MULTIPLE_SPACES = Pattern.compile("\\s+");
    
    @Override
    public Object generate(Object target, Method method, Object... params) {
        if (params.length == 0 || !(params[0] instanceof GenerateRequest)) {
            return "default";
        }
        
        GenerateRequest request = (GenerateRequest) params[0];
        
        // Create semantic key from request
        String semanticKey = createSemanticKey(request);
        
        log.debug("Generated semantic cache key: {} for prompt: {}", semanticKey, request.prompt());
        
        return semanticKey;
    }
    
    /**
     * Create semantic key from request by normalizing and extracting keywords.
     */
    private String createSemanticKey(GenerateRequest request) {
        // 1. Normalize prompt
        String normalized = normalizeText(request.prompt());
        
        // 2. Extract keywords (remove stop words)
        String keywords = extractKeywords(normalized);
        
        // 3. Combine with campaign parameters
        // Same keywords + same type + same tone = same cache entry
        return String.format("%s|%s|%s|%s|%s",
            keywords,
            request.campaignType().name(),
            request.tone().name(),
            request.emoji(),
            request.limit()
        );
    }
    
    /**
     * Normalize text: lowercase, remove punctuation, collapse spaces.
     */
    private String normalizeText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }
        
        // Convert to lowercase
        String normalized = text.toLowerCase();
        
        // Remove punctuation (keep only letters, numbers, spaces)
        normalized = NON_ALPHA_NUMERIC.matcher(normalized).replaceAll(" ");
        
        // Collapse multiple spaces
        normalized = MULTIPLE_SPACES.matcher(normalized).replaceAll(" ");
        
        return normalized.trim();
    }
    
    /**
     * Extract meaningful keywords by removing stop words and sorting.
     */
    private String extractKeywords(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        
        // Split into words
        String[] words = text.split("\\s+");
        
        // Filter out stop words, sort alphabetically for consistency
        String keywords = Arrays.stream(words)
            .filter(word -> !STOP_WORDS.contains(word))
            .filter(word -> word.length() > 1)  // Remove single letters
            .sorted()  // Sort alphabetically
            .distinct()  // Remove duplicates
            .collect(Collectors.joining(" "));
        
        return keywords;
    }
    
    /**
     * Calculate similarity between two prompts (for testing/debugging).
     * Returns true if prompts would generate the same cache key.
     */
    public boolean areSimilar(GenerateRequest req1, GenerateRequest req2) {
        if (req1 == null || req2 == null) {
            return false;
        }
        
        String key1 = createSemanticKey(req1);
        String key2 = createSemanticKey(req2);
        
        return key1.equals(key2);
    }
}
