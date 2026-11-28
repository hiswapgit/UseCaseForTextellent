package com.company.smsblast.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

/**
 * CORS configuration for frontend access control.
 * <p>
 * Requirements: 14.1, 14.2, 14.3, 14.4, 14.5
 * </p>
 */
@Configuration
public class CorsConfig {

    @Value("${cors.allowed-origin:http://localhost:5173}")
    private String allowedOrigin;

    /**
     * Configure CORS filter with allowed origin, methods, and headers.
     * <p>
     * Configuration:
     * <ul>
     *   <li>Allow origin from configuration (Requirement 14.1)</li>
     *   <li>Allow POST and OPTIONS methods (Requirement 14.2)</li>
     *   <li>Allow Content-Type header (Requirement 14.3)</li>
     *   <li>Max age 3600 seconds (Requirement 14.4)</li>
     *   <li>Credentials disabled (Requirement 14.5)</li>
     * </ul>
     * </p>
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        
        // Allow configured origin (Requirement 14.1)
        config.setAllowedOrigins(List.of(allowedOrigin, "http://localhost:8080"));
        
        // Allow POST and OPTIONS methods (Requirement 14.2)
        config.setAllowedMethods(List.of("POST", "OPTIONS", "GET"));
        
        // Allow Content-Type header (Requirement 14.3)
        config.setAllowedHeaders(List.of("Content-Type", "Accept"));
        
        // Max age 3600 seconds (Requirement 14.4)
        config.setMaxAge(3600L);
        
        // Disable credentials (Requirement 14.5)
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        
        return new CorsFilter(source);
    }
}
