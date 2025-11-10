package uz.dmbroker.backend.utils;

import org.json.JSONObject;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Utility class for Payme integration
 */
public class PaymeUtil {

    /**
     * Create an error response for Payme API
     *
     * @param code    Error code
     * @param message Error message
     * @param id      Request ID
     * @return ResponseEntity with error details
     */
    public static ResponseEntity<Object> errorResponse(int code, String message, Object id) {
        Map<String, Object> errorData = new HashMap<>();
        Map<String, Object> error = new HashMap<>();
        
        error.put("code", code);
        error.put("message", message);
        errorData.put("error", error);
        
        // If ID exists, include it in the response
        if (id != null) {
            errorData.put("id", id);
        }
        
        return ResponseEntity.ok(errorData);
    }
    
    /**
     * Validate Payme merchant credentials
     *
     * @param request  Request with X-Auth header
     * @param merchantKey Merchant's secret key
     * @return true if credentials are valid, false otherwise
     */
    public static boolean validateMerchant(String authHeader, String merchantKey) {
        if (authHeader == null || !authHeader.startsWith("Basic ")) {
            return false;
        }
        
        try {
            // Extract the Base64 part of the header
            String base64Credentials = authHeader.substring("Basic ".length());
            
            // Expected format: <merchant_id>:<merchant_key>
            return base64Credentials.endsWith(":" + merchantKey);
            
        } catch (Exception e) {
            return false;
        }
    }
} 