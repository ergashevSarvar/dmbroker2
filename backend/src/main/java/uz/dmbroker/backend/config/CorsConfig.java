package uz.dmbroker.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;

@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        
        // Allow all origins for now (can be restricted in production)
        config.setAllowedOrigins(Arrays.asList(
            "https://deklarantlar.uz", 
            "http://deklarantlar.uz", 
            "http://localhost:3000"
        ));
        
        // Allow all HTTP methods
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH", "HEAD"));
        
        // Allow common headers
        config.setAllowedHeaders(Arrays.asList(
            "Origin", 
            "Content-Type", 
            "Accept", 
            "Authorization", 
            "X-Requested-With", 
            "Access-Control-Request-Method", 
            "Access-Control-Request-Headers",
            "Access-Control-Allow-Origin"
        ));
        
        // Expose headers
        config.setExposedHeaders(Arrays.asList(
            "Access-Control-Allow-Origin", 
            "Access-Control-Allow-Credentials", 
            "Content-Disposition"
        ));
        
        // Critical for CORS handling:
        // Allow credentials but ensure frontend uses them correctly
        config.setAllowCredentials(false);
        
        // Cache preflight requests for 3600 seconds (1 hour)
        config.setMaxAge(3600L);
        
        // Apply CORS configuration to all paths
        source.registerCorsConfiguration("/**", config);
        
        // Apply specific configuration for certificate endpoints
        CorsConfiguration certificateConfig = new CorsConfiguration();
        certificateConfig.addAllowedOrigin("*");  // Allow all origins for public certificate endpoints
        certificateConfig.setAllowedMethods(Arrays.asList("GET", "OPTIONS"));
        certificateConfig.setAllowedHeaders(Arrays.asList("*"));
        certificateConfig.setMaxAge(3600L);
        certificateConfig.setAllowCredentials(false);  // Don't require credentials
        
        source.registerCorsConfiguration("/certificate/**", certificateConfig);
        
        return new CorsFilter(source);
    }
} 