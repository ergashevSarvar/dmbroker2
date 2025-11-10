package uz.dmbroker.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class PaymeAuthFilter extends HttpFilter {

    private static final String VALID_USERNAME = "Paycom";
    private static final String VALID_PASSWORD = "8K5qUxdec7Q#3rCgZ0v9fA#IxrG&uecEuB2w";

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Basic ")) {
            sendErrorResponse(response, -32504, "Authorization header is missing or invalid.");
            return;
        }

        try {
            // Extract and decode Basic Auth header
            String base64Credentials = authHeader.substring(6);
            String credentials = new String(Base64.getDecoder().decode(base64Credentials));
            String[] authParts = credentials.split(":", 2);

            // Validatsiya qilamiz
            if (authParts.length != 2 || !authParts[0].equals(VALID_USERNAME) || !authParts[1].equals(VALID_PASSWORD)) {
                sendErrorResponse(response, -32504, "Invalid authorization credentials.");
                return;
            }

            // Agar to'g'ri bo'lsa, davom ettirish
            chain.doFilter(request, response);

        } catch (IllegalArgumentException e) {
            sendErrorResponse(response, -32504, "Invalid Base64 encoding in Authorization header.");
        }
    }

    // Xatolik xabarini yuborish funksiyasi
    private void sendErrorResponse(HttpServletResponse response, int code, String message) throws IOException {
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpServletResponse.SC_OK);

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("jsonrpc", "2.0");
        errorResponse.put("error", Map.of("code", code, "message", message));

        ObjectMapper objectMapper = new ObjectMapper();
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }
    
}