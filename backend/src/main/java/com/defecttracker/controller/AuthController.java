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

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> userData) {
        logger.info("AuthController.register() called with username: {}", userData.get("username"));
        try {
            // Check if current user has permission to register users (only ADMIN)
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Only administrators can register new users");
                return ResponseEntity.status(403).body(errorResponse);
            }

            String username = userData.get("username");
            String email = userData.get("email");
            String password = userData.get("password");
            String firstName = userData.get("firstName");
            String lastName = userData.get("lastName");
            String roleStr = userData.get("role");

            // Validate required fields
            if (username == null || email == null || password == null || firstName == null || lastName == null) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "All fields are required");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Check if username already exists
            if (userRepository.findByUsername(username).isPresent()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Username already exists");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Check if email already exists
            if (userRepository.findByEmail(email).isPresent()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Email already exists");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Set default role if not provided
            User.Role role = User.Role.DEVELOPER;
            if (roleStr != null) {
                try {
                    role = User.Role.valueOf(roleStr.toUpperCase());
                } catch (IllegalArgumentException e) {
                    Map<String, String> errorResponse = new HashMap<>();
                    errorResponse.put("error", "Invalid role. Valid roles: ADMIN, MANAGER, DEVELOPER");
                    return ResponseEntity.badRequest().body(errorResponse);
                }
            }

            // Create new user
            User newUser = new User(username, email, password, role, firstName, lastName);
            userRepository.save(newUser);

            Map<String, String> response = new HashMap<>();
            response.put("message", "User registered successfully");
            logger.info("User registered successfully: {}", username);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Registration failed: {}", e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Registration failed");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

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
                // Set ADMIN permissions
                userMap.put("canViewClients", true);
                userMap.put("canDownloadClientReports", true);
                userMap.put("canPrepareReports", true);
                userMap.put("canEditReports", true);
                userMap.put("canDownloadReports", true);
                userMap.put("canAddClientApplications", true);
                userMap.put("canAccessClients", true);
                userMap.put("canAccessApplications", true);
                userMap.put("canAccessTestPlans", true);
                userMap.put("canAccessVaptReports", true);
                userMap.put("canViewOnlyVaptReports", true);
                userMap.put("canAccessDefects", true);
                userMap.put("canAccessUserManagement", true);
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
                // Set ADMIN permissions
                userMap.put("canViewClients", true);
                userMap.put("canDownloadClientReports", true);
                userMap.put("canPrepareReports", true);
                userMap.put("canEditReports", true);
                userMap.put("canDownloadReports", true);
                userMap.put("canAddClientApplications", true);
                userMap.put("canAccessClients", true);
                userMap.put("canAccessApplications", true);
                userMap.put("canAccessTestPlans", true);
                userMap.put("canAccessVaptReports", true);
                userMap.put("canViewOnlyVaptReports", true);
                userMap.put("canAccessDefects", true);
                userMap.put("canAccessUserManagement", true);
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
                    // Ensure permissions are set based on role for existing users
                    if (user.getRole() == User.Role.ADMIN) {
                        user.setCanViewClients(true);
                        user.setCanDownloadClientReports(true);
                        user.setCanPrepareReports(true);
                        user.setCanEditReports(true);
                        user.setCanDownloadReports(true);
                        user.setCanAddClientApplications(true);
                        user.setCanAccessClients(true);
                        user.setCanAccessApplications(true);
                        user.setCanAccessTestPlans(true);
                        user.setCanAccessVaptReports(true);
                        user.setCanViewOnlyVaptReports(true);
                        user.setCanAccessDefects(true);
                        user.setCanAccessUserManagement(true);
                    } else if (user.getRole() == User.Role.MANAGER) {
                        user.setCanViewClients(false);
                        user.setCanDownloadClientReports(false);
                        user.setCanPrepareReports(false);
                        user.setCanEditReports(false);
                        user.setCanDownloadReports(true);
                        user.setCanAddClientApplications(false);
                        user.setCanAccessClients(false);
                        user.setCanAccessApplications(true);
                        user.setCanAccessTestPlans(false);
                        user.setCanAccessVaptReports(true); // Tab access for view-only
                        user.setCanViewOnlyVaptReports(true);
                        user.setCanAccessDefects(true);
                        user.setCanAccessUserManagement(false);
                    } else if (user.getRole() == User.Role.DEVELOPER) {
                        user.setCanViewClients(false);
                        user.setCanDownloadClientReports(false);
                        user.setCanPrepareReports(false);
                        user.setCanEditReports(false);
                        user.setCanDownloadReports(false);
                        user.setCanAddClientApplications(false);
                        user.setCanAccessClients(false);
                        user.setCanAccessApplications(false);
                        user.setCanAccessTestPlans(false);
                        user.setCanAccessVaptReports(false);
                        user.setCanViewOnlyVaptReports(true); // Only VAPT reports view-only
                        user.setCanAccessDefects(false);
                        user.setCanAccessUserManagement(false);
                    }
                    userRepository.save(user); // Save updated permissions

                    Map<String, Object> response = new HashMap<>();
                    Map<String, Object> userMap = new HashMap<>();
                    userMap.put("id", user.getId());
                    userMap.put("username", user.getUsername());
                    userMap.put("email", user.getEmail());
                    userMap.put("role", user.getRole().toString());
                    userMap.put("firstName", user.getFirstName());
                    userMap.put("lastName", user.getLastName());
                    // Add permissions
                    userMap.put("canViewClients", user.getCanViewClients());
                    userMap.put("canDownloadClientReports", user.getCanDownloadClientReports());
                    userMap.put("canPrepareReports", user.getCanPrepareReports());
                    userMap.put("canEditReports", user.getCanEditReports());
                    userMap.put("canDownloadReports", user.getCanDownloadReports());
                    userMap.put("canAddClientApplications", user.getCanAddClientApplications());
                    userMap.put("canAccessClients", user.getCanAccessClients());
                    userMap.put("canAccessApplications", user.getCanAccessApplications());
                    userMap.put("canAccessTestPlans", user.getCanAccessTestPlans());
                    userMap.put("canAccessVaptReports", user.getCanAccessVaptReports());
                    userMap.put("canViewOnlyVaptReports", user.getCanViewOnlyVaptReports());
                    userMap.put("canAccessDefects", user.getCanAccessDefects());
                    userMap.put("canAccessUserManagement", user.getCanAccessUserManagement());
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
