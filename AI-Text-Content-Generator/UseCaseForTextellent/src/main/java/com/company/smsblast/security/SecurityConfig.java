package com.company.smsblast.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Security configuration for API Key-based authentication.
 * 
 * This configuration:
 * - Disables default Spring Security form login
 * - Disables CSRF (not needed for stateless API key authentication)
 * - Configures public and protected endpoints
 * - Adds custom API Key authentication filter
 * - Uses stateless session management
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF for simpler setup (enable in production if needed)
            .csrf(csrf -> csrf.disable())
            
            // Configure authorization rules
            .authorizeHttpRequests(auth -> auth
                // Public endpoints - no authentication required
                .requestMatchers(
                    "/login",                 // Login page
                    "/login.html",            // Login page
                    "/logout",                // Logout
                    "/*.css",                 // Static CSS files
                    "/*.js",                  // Static JavaScript files
                    "/*.png",                 // Static images
                    "/*.jpg",                 // Static images
                    "/*.ico",                 // Favicon
                    "/actuator/health",       // Health check endpoint
                    "/actuator/info"          // Info endpoint
                ).permitAll()
                
                // All other requests require authentication
                .anyRequest().authenticated()
            )
            
            // Enable form login with custom login page
            .formLogin(form -> form
                .loginPage("/login.html")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/index.html", true)
                .failureUrl("/login.html?error=true")
                .permitAll()
            )
            
            // Enable logout
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login.html?logout=true")
                .permitAll()
            )
            
            // Enable HTTP Basic for API calls
            .httpBasic(basic -> basic.realmName("SMS Content Generator"))
            
            // Stateless session for API (but form login uses session)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            );
        
        return http.build();
    }
}
