package uz.dmbroker.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.response.AuthResponse;
import uz.dmbroker.backend.response.ForgotPasswordRequest;
import uz.dmbroker.backend.response.LoginRequest;
import uz.dmbroker.backend.response.RefreshTokenRequest;
import uz.dmbroker.backend.response.ResetPasswordRequest;
import uz.dmbroker.backend.service.ForgetPasswordService;
import uz.dmbroker.backend.service.UserService;
import uz.dmbroker.backend.service.impl.JwtService;
import uz.dmbroker.backend.service.impl.UserDetailsServiceImpl;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:3000", allowedHeaders = "*", exposedHeaders = "*", allowCredentials = "true")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;
    private final ForgetPasswordService forgetPasswordService;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService, 
                         UserDetailsServiceImpl userDetailsService, ForgetPasswordService forgetPasswordService,
                         UserService userService, PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.forgetPasswordService = forgetPasswordService;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {
        try {
            // Save the user's password in plain text for future reference
            user.setPasswordOpen(user.getPassword());
            
            // Encrypt the password
            user.setPassword(passwordEncoder.encode(user.getPassword()));
            
            // Save the user
            User savedUser = userService.save(user);
            
            // Generate tokens
            String accessToken = jwtService.generateToken(savedUser);
            String refreshToken = jwtService.generateRefreshToken(savedUser);
            
            return ResponseEntity.ok(new AuthResponse(accessToken, refreshToken, savedUser.getUsername()));
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            // Log the incoming request
            System.out.println("Login attempt for username: " + request.getUsername());
            System.out.println("Request body: " + request);
            
            if (request.getUsername() == null || request.getPassword() == null) {
                throw new IllegalArgumentException("Username va parol bo'sh bo'lishi mumkin emas");
            }
            
            // First, check if user exists
            UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());
            
            // Then try to authenticate
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
            
            // If authentication successful, generate tokens
            String accessToken = jwtService.generateToken(userDetails);
            String refreshToken = jwtService.generateRefreshToken(userDetails);
            
            // Log successful login
            System.out.println("Login successful for user: " + request.getUsername());
            
            return ResponseEntity.ok(new AuthResponse(accessToken, refreshToken, userDetails.getUsername()));
        } catch (BadCredentialsException e) {
            System.out.println("Bad credentials for user: " + request.getUsername());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Noto'g'ri login yoki parol");
            return ResponseEntity.status(401).body(errorResponse);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid request: " + e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            System.out.println("Login error: " + e.getMessage());
            e.printStackTrace();
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Tizimga kirishda xatolik yuz berdi: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody RefreshTokenRequest request) {
        try {
            String refreshToken = request.getRefreshToken();
            String username = jwtService.extractUsernameFromRefreshToken(refreshToken);
            
            if (username != null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                
                if (jwtService.validateRefreshToken(refreshToken, userDetails)) {
                    String newAccessToken = jwtService.generateToken(userDetails);
                    String newRefreshToken = jwtService.generateRefreshToken(userDetails);
                    
                    return ResponseEntity.ok(new AuthResponse(newAccessToken, newRefreshToken, username));
                }
            }
            
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid refresh token");
            return ResponseEntity.status(401).body(errorResponse);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        try {
            forgetPasswordService.createForgetPasswordRequest(request.getUsername());
            
            Map<String, String> response = new HashMap<>();
            response.put("message", "Parolni tiklash uchun ko'rsatmalar emailingizga yuborildi");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    @PostMapping("/verify-code")
    public ResponseEntity<?> verifyCode(@RequestBody Map<String, String> request) {
        try {
            String username = request.get("username");
            String code = request.get("code");
            
            boolean isValid = forgetPasswordService.verifyForgetPasswordCode(username, code);
            
            Map<String, Boolean> response = new HashMap<>();
            response.put("valid", isValid);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordRequest request) {
        try {
            forgetPasswordService.resetPassword(request.getUsername(), request.getCode(), request.getNewPassword());
            
            Map<String, String> response = new HashMap<>();
            response.put("message", "Parol muvaffaqiyatli yangilandi");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}
