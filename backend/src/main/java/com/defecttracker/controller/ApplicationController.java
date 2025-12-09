package com.defecttracker.controller;

import com.defecttracker.entity.Application;
import com.defecttracker.entity.User;
import com.defecttracker.repository.UserRepository;
import com.defecttracker.service.ApplicationService;
import com.defecttracker.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/applications")
@CrossOrigin(origins = "*")
public class ApplicationController {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthService authService;

    @PostMapping
    public ResponseEntity<Application> createApplication(@RequestBody Application application) {
        Application createdApplication = applicationService.createApplication(application);
        return ResponseEntity.ok(createdApplication);
    }

    @PostMapping("/bulk")
    public ResponseEntity<?> bulkCreateApplications(@RequestBody List<Application> applications) {
        try {
            List<Application> createdApplications = applicationService.bulkCreateApplications(applications);
            return ResponseEntity.ok(createdApplications);
        } catch (IllegalArgumentException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    @GetMapping
    public ResponseEntity<List<Application>> getAllApplications() {
        // Check if current user has access to applications
        User currentUser = authService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(401).build();
        }

        // Only allow access if user can access applications tab
        if (!currentUser.getCanAccessApplications()) {
            return ResponseEntity.status(403).build();
        }

        List<Application> applications = applicationService.getAllApplications();

        // Filter to only accessible applications for non-admin users
        if (currentUser.getRole() != User.Role.ADMIN) {
            List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                    .map(Application::getId)
                    .collect(Collectors.toList());
            applications = applications.stream()
                    .filter(app -> accessibleApplicationIds.contains(app.getId()))
                    .collect(Collectors.toList());
        }

        return ResponseEntity.ok(applications);
    }

    @GetMapping("/paged")
    public ResponseEntity<Page<Application>> getApplications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Application> applications = applicationService.getApplications(pageable);
        return ResponseEntity.ok(applications);
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<Application>> getApplicationsByClient(@PathVariable Long clientId) {
        List<Application> applications = applicationService.getApplicationsByClient(clientId);

        // Get current user for permission filtering
        User currentUser = authService.getCurrentUser();
        if (currentUser != null && currentUser.getRole() == User.Role.DEVELOPER) {
            // Developers can only see applications they have access to (for VAPT reports)
            List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                    .map(Application::getId)
                    .collect(Collectors.toList());
            applications = applications.stream()
                    .filter(application -> accessibleApplicationIds.contains(application.getId()))
                    .collect(Collectors.toList());
        }
        // Managers and Admins can see all applications

        return ResponseEntity.ok(applications);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Application> getApplicationById(@PathVariable Long id) {
        return applicationService.getApplicationById(id)
                .map(application -> ResponseEntity.ok(application))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Application> updateApplication(@PathVariable Long id, @RequestBody Application application) {
        try {
            Application updatedApplication = applicationService.updateApplication(id, application);
            return ResponseEntity.ok(updatedApplication);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteApplication(@PathVariable Long id) {
        applicationService.deleteApplication(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/client/{clientId}/search")
    public ResponseEntity<List<Application>> searchApplicationsByClient(
            @PathVariable Long clientId,
            @RequestParam String search) {
        List<Application> applications = applicationService.searchApplicationsByClient(clientId, search);
        return ResponseEntity.ok(applications);
    }
}
