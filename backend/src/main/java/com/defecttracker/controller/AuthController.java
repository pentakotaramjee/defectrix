package com.defecttracker.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.defecttracker.entity.User;
import com.defecttracker.repository.UserRepository;
import com.defecttracker.service.AuthService;
import com.defecttracker.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/test")
    public ResponseEntity<?> test() {
        logger.info("AuthController.test() called - Backend is reachable");
        Map<String, String> response = new HashMap<>();
        response.put("message", "Auth controller is working");
        return ResponseEntity.ok(response);
    }

    // Registration removed - only admin user needed

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credentials) {
        logger.info("AuthController.login() called with username: {}", credentials.get("username"));
        try {
            String username = credentials.get("username");
            String password = credentials.get("password");

            // Check hardcoded users first
            if ("admin".equals(username) && "admin".equals(password)) {
                Map<String, Object> response = new HashMap<>();
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("id", 1L);
                userMap.put("username", "admin");
                userMap.put("email", "admin@defecttracker.com");
                userMap.put("role", "ADMIN");
                userMap.put("firstName", "System");
                userMap.put("lastName", "Administrator");
                response.put("user", userMap);
                response.put("token", jwtUtil.generateToken("admin", "ADMIN"));
                logger.info("Login successful for user: {}", username);
                return ResponseEntity.ok(response);
            }

            // Check hardcoded ramjee user
            if ("ramjee".equals(username) && "password".equals(password)) {
                Map<String, Object> response = new HashMap<>();
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("id", 2L);
                userMap.put("username", "ramjee");
                userMap.put("email", "ramjee@defecttracker.com");
                userMap.put("role", "ADMIN");
                userMap.put("firstName", "Ramjee");
                userMap.put("lastName", "Admin");
                response.put("user", userMap);
                response.put("token", jwtUtil.generateToken("ramjee", "ADMIN"));
                logger.info("Login successful for user: {}", username);
                return ResponseEntity.ok(response);
            }

            // Authenticate against database for other users
            Optional<User> userOptional = userRepository.findByUsername(username);
            if (userOptional.isPresent()) {
                User user = userOptional.get();
                if (user.getIsActive() && password.equals(user.getPasswordHash())) {
                    Map<String, Object> response = new HashMap<>();
                    Map<String, Object> userMap = new HashMap<>();
                    userMap.put("id", user.getId());
                    userMap.put("username", user.getUsername());
                    userMap.put("email", user.getEmail());
                    userMap.put("role", user.getRole().toString());
                    userMap.put("firstName", user.getFirstName());
                    userMap.put("lastName", user.getLastName());
                    response.put("user", userMap);
                    response.put("token", jwtUtil.generateToken(user.getUsername(), user.getRole().toString()));
                    logger.info("Login successful for user: {}", username);
                    return ResponseEntity.ok(response);
                }
            }

            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid credentials");
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            logger.error("Login failed for user: {} - Error: {}", credentials.get("username"), e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid credentials");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(@RequestHeader("Authorization") String token) {
        try {
            String jwtToken = token.substring(7); // Remove "Bearer " prefix
            boolean isValid = authService.validateToken(jwtToken);
            Map<String, Boolean> response = new HashMap<>();
            response.put("valid", isValid);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Boolean> response = new HashMap<>();
            response.put("valid", false);
            return ResponseEntity.ok(response);
        }
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestHeader("Authorization") String token, @RequestBody Map<String, String> profileData) {
        logger.info("AuthController.updateProfile() called");
        try {
            String jwtToken = token.substring(7); // Remove "Bearer " prefix
            String username = jwtUtil.extractUsername(jwtToken);

            Optional<User> userOptional = userRepository.findByUsername(username);
            if (userOptional.isPresent()) {
                User user = userOptional.get();

                // Update user details
                user.setFirstName(profileData.get("firstName"));
                user.setLastName(profileData.get("lastName"));
                user.setEmail(profileData.get("email"));
                user.setUpdatedAt(LocalDateTime.now());

                userRepository.save(user);

                Map<String, Object> response = new HashMap<>();
                response.put("message", "Profile updated successfully");
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("id", user.getId());
                userMap.put("username", user.getUsername());
                userMap.put("email", user.getEmail());
                userMap.put("firstName", user.getFirstName());
                userMap.put("lastName", user.getLastName());
                userMap.put("role", user.getRole().toString());
                response.put("user", userMap);

                logger.info("Profile updated for user: {}", username);
                return ResponseEntity.ok(response);
            } else {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "User not found");
                return ResponseEntity.badRequest().body(errorResponse);
            }
        } catch (Exception e) {
            logger.error("Profile update failed: {}", e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to update profile");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PutMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestHeader("Authorization") String token, @RequestBody Map<String, String> passwordData) {
        logger.info("AuthController.changePassword() called");
        try {
            String jwtToken = token.substring(7); // Remove "Bearer " prefix
            String username = jwtUtil.extractUsername(jwtToken);

            Optional<User> userOptional = userRepository.findByUsername(username);
            if (userOptional.isPresent()) {
                User user = userOptional.get();

                String currentPassword = passwordData.get("currentPassword");
                String newPassword = passwordData.get("newPassword");

                // For hardcoded users, check against known passwords
                boolean passwordValid = false;
                if ("admin".equals(username) && "admin".equals(currentPassword)) {
                    passwordValid = true;
                } else if ("ramjee".equals(username) && "password".equals(currentPassword)) {
                    passwordValid = true;
                } else if (currentPassword.equals(user.getPasswordHash())) {
                    passwordValid = true;
                }

                if (!passwordValid) {
                    Map<String, String> errorResponse = new HashMap<>();
                    errorResponse.put("error", "Current password is incorrect");
                    return ResponseEntity.badRequest().body(errorResponse);
                }

                // Update password
                user.setPasswordHash(newPassword);
                user.setUpdatedAt(LocalDateTime.now());
                userRepository.save(user);

                Map<String, String> response = new HashMap<>();
                response.put("message", "Password changed successfully");

                logger.info("Password changed for user: {}", username);
                return ResponseEntity.ok(response);
            } else {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "User not found");
                return ResponseEntity.badRequest().body(errorResponse);
            }
        } catch (Exception e) {
            logger.error("Password change failed: {}", e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to change password");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }
}
