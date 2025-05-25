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
import java.util.Optional;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*", allowedHeaders = "*", exposedHeaders = "*")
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
            // Username tekshirish (case-insensitive)
            String username = user.getUsername().toLowerCase();
            if (userService.existsByUsernameIgnoreCase(username)) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "username_exists");
                errorResponse.put("message", "Ushbu loginli foydalanuvchi tizimda mavjud");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Email tekshirish (case-insensitive)
            String email = user.getEmail().toLowerCase();
            if (userService.existsByEmailIgnoreCase(email)) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "email_exists");
                errorResponse.put("message", "Ushbu email allaqachon ro'yxatdan o'tgan");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // PINFL tekshirish
            if (userService.existsByPinfl(user.getPinfl())) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "pinfl_exists");
                errorResponse.put("message", "Ushbu PINFL tizimda mavjud");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Save the user's password in plain text for future reference
            user.setPasswordOpen(user.getPassword());
            
            // Encrypt the password
            user.setPassword(passwordEncoder.encode(user.getPassword()));
            
            // Don't use the roles from the request - they might not exist in the database
            // Instead, set a default role or leave it empty for now
            user.setRoles(null);
            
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
            
            if (request.getUsername() == null || request.getPassword() == null) {
                throw new IllegalArgumentException("Username va parol bo'sh bo'lishi mumkin emas");
            }
            
            // Case-insensitive username search
            String username = request.getUsername().toLowerCase();
            Optional<User> userOptional = userService.findByUsernameIgnoreCase(username);
            
            if (userOptional.isEmpty()) {
                throw new BadCredentialsException("Noto'g'ri login yoki parol");
            }
            
            User user = userOptional.get();
            
            // Then try to authenticate with the actual username from database
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getUsername(), request.getPassword())
            );
            
            // If authentication successful, generate tokens
            String accessToken = jwtService.generateToken(user);
            String refreshToken = jwtService.generateRefreshToken(user);
            
            // Log successful login
            System.out.println("Login successful for user: " + user.getUsername());
            
            return ResponseEntity.ok(new AuthResponse(accessToken, refreshToken, user.getUsername()));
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

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@RequestHeader("Authorization") String token) {
        try {
            if (token != null && token.startsWith("Bearer ")) {
                String jwt = token.substring(7);
                String username = jwtService.extractUsername(jwt);
                
                // Get full user details from database
                User user = userService.findByUsername(username)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
                
                if (jwtService.validateToken(jwt, user)) {
                    // Create response with all user details
                    Map<String, Object> response = new HashMap<>();
                    response.put("id", user.getId());
                    response.put("username", user.getUsername());
                    response.put("pinfl", user.getPinfl());
                    response.put("firstName", user.getFirstName());
                    response.put("lastName", user.getLastName());
                    response.put("fatherName", user.getFatherName());
                    response.put("fullName", user.getFullName());
                    response.put("passportNo", user.getPassportNo());
                    response.put("passportDate", user.getPassportDate());
                    response.put("passportBirthDate", user.getPassportBirthDate());
                    response.put("address", user.getAddress());
                    response.put("phone", user.getPhone());
                    response.put("email", user.getEmail());
                    response.put("gender", user.getGender());
                    
                    return ResponseEntity.ok(response);
                }
            }
            return ResponseEntity.status(401).body("Invalid token");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error getting user details: " + e.getMessage());
        }
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> request, @RequestHeader("Authorization") String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Invalid token");
            }

            String jwt = token.substring(7);
            String username = jwtService.extractUsername(jwt);

            if (username == null) {
                return ResponseEntity.status(401).body("Invalid token");
            }

            // Get the user
            User user = userService.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

            // Verify current password
            String currentPassword = request.get("currentPassword");
            String newPassword = request.get("newPassword");
            
            if (currentPassword == null || newPassword == null) {
                throw new IllegalArgumentException("Current password and new password are required");
            }

            // Check if current password matches
            if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
                return ResponseEntity.status(400).body(Map.of("error", "Current password is incorrect"));
            }

            // Update password
            user.setPassword(passwordEncoder.encode(newPassword));
            user.setPasswordOpen(newPassword); // Also update the plain text version
            userService.save(user);

            return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    @PostMapping("/update-profile")
    public ResponseEntity<?> updateProfile(@RequestBody User updatedUser, @RequestHeader("Authorization") String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Invalid token");
            }

            String jwt = token.substring(7);
            String username = jwtService.extractUsername(jwt);

            if (username == null) {
                return ResponseEntity.status(401).body("Invalid token");
            }

            // Get the current user
            User currentUser = userService.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

            // Update user fields
            currentUser.setFirstName(updatedUser.getFirstName());
            currentUser.setLastName(updatedUser.getLastName());
            currentUser.setFatherName(updatedUser.getFatherName());
            currentUser.setFullName(updatedUser.getFullName());
            currentUser.setPassportNo(updatedUser.getPassportNo());
            currentUser.setPassportDate(updatedUser.getPassportDate());
            currentUser.setPassportBirthDate(updatedUser.getPassportBirthDate());
            currentUser.setAddress(updatedUser.getAddress());
            currentUser.setPhone(updatedUser.getPhone());
            currentUser.setEmail(updatedUser.getEmail());
            currentUser.setGender(updatedUser.getGender());

            // Save the updated user
            User savedUser = userService.save(currentUser);

            // Create response with updated user details
            Map<String, Object> response = new HashMap<>();
            response.put("username", savedUser.getUsername());
            response.put("pinfl", savedUser.getPinfl());
            response.put("firstName", savedUser.getFirstName());
            response.put("lastName", savedUser.getLastName());
            response.put("fatherName", savedUser.getFatherName());
            response.put("fullName", savedUser.getFullName());
            response.put("passportNo", savedUser.getPassportNo());
            response.put("passportDate", savedUser.getPassportDate());
            response.put("passportBirthDate", savedUser.getPassportBirthDate());
            response.put("address", savedUser.getAddress());
            response.put("phone", savedUser.getPhone());
            response.put("email", savedUser.getEmail());
            response.put("gender", savedUser.getGender());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}
