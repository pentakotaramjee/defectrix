package com.defecttracker.service;

import com.defecttracker.entity.User;
import com.defecttracker.repository.UserRepository;
import com.defecttracker.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    public String generateToken(String username, String role) {
        return jwtUtil.generateToken(username, role);
    }

    public boolean validateToken(String token) {
        try {
            return jwtUtil.validateToken(token);
        } catch (Exception e) {
            return false;
        }
    }

    public User getCurrentUser() {
        try {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();

            // Handle hardcoded users
            if ("admin".equals(username) || "ramjee".equals(username)) {
                User adminUser = new User();
                adminUser.setUsername(username);
                adminUser.setRole(User.Role.ADMIN);
                adminUser.setCanViewClients(true);
                adminUser.setCanDownloadClientReports(true);
                adminUser.setCanPrepareReports(true);
                adminUser.setCanEditReports(true);
                adminUser.setCanDownloadReports(true);
                adminUser.setCanAddClientApplications(true);
                adminUser.setCanAccessClients(true);
                adminUser.setCanAccessApplications(true);
                adminUser.setCanAccessTestPlans(true);
                adminUser.setCanAccessVaptReports(true);
                adminUser.setCanViewOnlyVaptReports(true);
                adminUser.setCanAccessDefects(true);
                adminUser.setCanAccessUserManagement(true);
                return adminUser;
            }

            Optional<User> userOptional = userRepository.findByUsername(username);
            return userOptional.orElse(null);
        } catch (Exception e) {
            return null;
        }
    }
}
