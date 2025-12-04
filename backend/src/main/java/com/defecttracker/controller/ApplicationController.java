package com.defecttracker.controller;

import com.defecttracker.entity.Application;
import com.defecttracker.entity.User;
import com.defecttracker.repository.UserRepository;
import com.defecttracker.service.ApplicationService;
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
        List<Application> applications = applicationService.getAllApplications();

        // Get current user for permission filtering
        try {
            org.springframework.security.core.Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                String username = authentication.getName();
                Optional<User> userOptional = userRepository.findByUsername(username);
                if (userOptional.isPresent()) {
                    User currentUser = userOptional.get();

                    // For view-only VAPT reports users, filter to only accessible applications
                    if (!currentUser.getCanAccessApplications() && currentUser.getCanViewOnlyVaptReports()) {
                        List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                                .map(Application::getId)
                                .collect(Collectors.toList());
                        applications = applications.stream()
                                .filter(application -> accessibleApplicationIds.contains(application.getId()))
                                .collect(Collectors.toList());
                    }
                }
            }
        } catch (Exception e) {
            // If user authentication fails, return all applications (fallback for admin)
            System.out.println("Could not get current user for application filtering: " + e.getMessage());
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
        try {
            org.springframework.security.core.Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                String username = authentication.getName();
                Optional<User> userOptional = userRepository.findByUsername(username);
                if (userOptional.isPresent()) {
                    User currentUser = userOptional.get();

                    // For view-only VAPT reports users, filter to only accessible applications
                    if (!currentUser.getCanAccessApplications() && currentUser.getCanViewOnlyVaptReports()) {
                        List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                                .map(Application::getId)
                                .collect(Collectors.toList());
                        applications = applications.stream()
                                .filter(application -> accessibleApplicationIds.contains(application.getId()))
                                .collect(Collectors.toList());
                    }
                }
            }
        } catch (Exception e) {
            // If user authentication fails, return all applications (fallback for admin)
            System.out.println("Could not get current user for application filtering: " + e.getMessage());
        }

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
