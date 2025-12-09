package com.defecttracker.controller;

import com.defecttracker.entity.User;
import com.defecttracker.entity.Client;
import com.defecttracker.entity.Application;
import com.defecttracker.repository.UserRepository;
import com.defecttracker.repository.ClientRepository;
import com.defecttracker.repository.ApplicationRepository;
import com.defecttracker.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/users")
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private AuthService authService;

    @GetMapping
    public ResponseEntity<?> getAllUsers() {
        try {
            // Check if current user has access to user management
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || !currentUser.getCanAccessUserManagement()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Access denied");
                return ResponseEntity.status(403).body(errorResponse);
            }

            List<User> users = userRepository.findAll();
            List<Map<String, Object>> userMaps = users.stream().map(user -> {
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("id", user.getId());
                userMap.put("username", user.getUsername());
                userMap.put("email", user.getEmail());
                userMap.put("firstName", user.getFirstName());
                userMap.put("lastName", user.getLastName());
                userMap.put("role", user.getRole().toString());
                userMap.put("isActive", user.getIsActive());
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
                userMap.put("accessibleClients", user.getAccessibleClients().stream()
                    .map(client -> {
                        Map<String, Object> clientMap = new HashMap<>();
                        clientMap.put("id", client.getId());
                        clientMap.put("clientName", client.getClientName());
                        return clientMap;
                    })
                    .collect(Collectors.toList()));
                userMap.put("accessibleApplications", user.getAccessibleApplications().stream()
                    .map(application -> {
                        Map<String, Object> appMap = new HashMap<>();
                        appMap.put("id", application.getId());
                        appMap.put("applicationName", application.getApplicationName());
                        Map<String, Object> clientMap = new HashMap<>();
                        clientMap.put("id", application.getClient().getId());
                        clientMap.put("clientName", application.getClient().getClientName());
                        appMap.put("client", clientMap);
                        return appMap;
                    })
                    .collect(Collectors.toList()));
                return userMap;
            }).collect(Collectors.toList());

            return ResponseEntity.ok(userMaps);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to fetch users");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        try {
            Optional<User> userOptional = userRepository.findById(id);
            if (userOptional.isPresent()) {
                User user = userOptional.get();
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("id", user.getId());
                userMap.put("username", user.getUsername());
                userMap.put("email", user.getEmail());
                userMap.put("firstName", user.getFirstName());
                userMap.put("lastName", user.getLastName());
                userMap.put("role", user.getRole().toString());
                userMap.put("isActive", user.getIsActive());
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
                userMap.put("accessibleClients", user.getAccessibleClients().stream()
                    .map(client -> {
                        Map<String, Object> clientMap = new HashMap<>();
                        clientMap.put("id", client.getId());
                        clientMap.put("clientName", client.getClientName());
                        return clientMap;
                    })
                    .collect(Collectors.toList()));
                userMap.put("accessibleApplications", user.getAccessibleApplications().stream()
                    .map(application -> {
                        Map<String, Object> appMap = new HashMap<>();
                        appMap.put("id", application.getId());
                        appMap.put("applicationName", application.getApplicationName());
                        Map<String, Object> clientMap = new HashMap<>();
                        clientMap.put("id", application.getClient().getId());
                        clientMap.put("clientName", application.getClient().getClientName());
                        appMap.put("client", clientMap);
                        return appMap;
                    })
                    .collect(Collectors.toList()));
                return ResponseEntity.ok(userMap);
            } else {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "User not found");
                return ResponseEntity.badRequest().body(errorResponse);
            }
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to fetch user");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PutMapping("/{id}/permissions")
    public ResponseEntity<?> updateUserPermissions(@PathVariable Long id, @RequestBody Map<String, Object> permissionsData) {
        try {
            // Check if current user has access to user management
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || !currentUser.getCanAccessUserManagement()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Access denied");
                return ResponseEntity.status(403).body(errorResponse);
            }

            Optional<User> userOptional = userRepository.findById(id);
            if (userOptional.isPresent()) {
                User user = userOptional.get();

                // Update permissions
                if (permissionsData.containsKey("canViewClients")) {
                    user.setCanViewClients((Boolean) permissionsData.get("canViewClients"));
                }
                if (permissionsData.containsKey("canDownloadClientReports")) {
                    user.setCanDownloadClientReports((Boolean) permissionsData.get("canDownloadClientReports"));
                }
                if (permissionsData.containsKey("canPrepareReports")) {
                    user.setCanPrepareReports((Boolean) permissionsData.get("canPrepareReports"));
                }
                if (permissionsData.containsKey("canEditReports")) {
                    user.setCanEditReports((Boolean) permissionsData.get("canEditReports"));
                }
                if (permissionsData.containsKey("canDownloadReports")) {
                    user.setCanDownloadReports((Boolean) permissionsData.get("canDownloadReports"));
                }
                if (permissionsData.containsKey("canAddClientApplications")) {
                    user.setCanAddClientApplications((Boolean) permissionsData.get("canAddClientApplications"));
                }
                if (permissionsData.containsKey("canAccessClients")) {
                    user.setCanAccessClients((Boolean) permissionsData.get("canAccessClients"));
                }
                if (permissionsData.containsKey("canAccessApplications")) {
                    user.setCanAccessApplications((Boolean) permissionsData.get("canAccessApplications"));
                }
                if (permissionsData.containsKey("canAccessTestPlans")) {
                    user.setCanAccessTestPlans((Boolean) permissionsData.get("canAccessTestPlans"));
                }
                if (permissionsData.containsKey("canAccessVaptReports")) {
                    user.setCanAccessVaptReports((Boolean) permissionsData.get("canAccessVaptReports"));
                }
                if (permissionsData.containsKey("canViewOnlyVaptReports")) {
                    user.setCanViewOnlyVaptReports((Boolean) permissionsData.get("canViewOnlyVaptReports"));
                }
                if (permissionsData.containsKey("canAccessDefects")) {
                    user.setCanAccessDefects((Boolean) permissionsData.get("canAccessDefects"));
                }
                if (permissionsData.containsKey("canAccessUserManagement")) {
                    user.setCanAccessUserManagement((Boolean) permissionsData.get("canAccessUserManagement"));
                }

                // Update accessible clients
                if (permissionsData.containsKey("accessibleClientIds")) {
                    @SuppressWarnings("unchecked")
                    List<Long> clientIds = ((List<?>) permissionsData.get("accessibleClientIds")).stream()
                        .map(obj -> ((Number) obj).longValue())
                        .collect(Collectors.toList());
                    List<Client> clients = clientRepository.findAllById(clientIds);
                    user.setAccessibleClients(clients);
                }

                // Update accessible applications
                if (permissionsData.containsKey("accessibleApplicationIds")) {
                    @SuppressWarnings("unchecked")
                    List<Long> applicationIds = ((List<?>) permissionsData.get("accessibleApplicationIds")).stream()
                        .map(obj -> ((Number) obj).longValue())
                        .collect(Collectors.toList());
                    List<Application> applications = applicationRepository.findAllById(applicationIds);
                    user.setAccessibleApplications(applications);
                }

                userRepository.save(user);

                Map<String, String> response = new HashMap<>();
                response.put("message", "User permissions updated successfully");
                return ResponseEntity.ok(response);
            } else {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "User not found");
                return ResponseEntity.badRequest().body(errorResponse);
            }
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to update user permissions");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        try {
            // Check if current user has access to user management
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || !currentUser.getCanAccessUserManagement()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Access denied");
                return ResponseEntity.status(403).body(errorResponse);
            }

            Optional<User> userOptional = userRepository.findById(id);
            if (userOptional.isPresent()) {
                userRepository.deleteById(id);
                Map<String, String> response = new HashMap<>();
                response.put("message", "User deleted successfully");
                return ResponseEntity.ok(response);
            } else {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "User not found");
                return ResponseEntity.badRequest().body(errorResponse);
            }
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to delete user");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @GetMapping("/clients")
    public ResponseEntity<?> getAllClients() {
        try {
            List<Client> clients = clientRepository.findAll();
            List<Map<String, Object>> clientMaps = clients.stream()
                .map(client -> {
                    Map<String, Object> clientMap = new HashMap<>();
                    clientMap.put("id", client.getId());
                    clientMap.put("clientName", client.getClientName());
                    return clientMap;
                })
                .collect(Collectors.toList());
            return ResponseEntity.ok(clientMaps);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to fetch clients");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @GetMapping("/applications")
    public ResponseEntity<?> getAllApplications() {
        try {
            List<Application> applications = applicationRepository.findAll();
            List<Map<String, Object>> appMaps = applications.stream()
                .map(application -> {
                    Map<String, Object> appMap = new HashMap<>();
                    appMap.put("id", application.getId());
                    appMap.put("applicationName", application.getApplicationName());
                    Map<String, Object> clientMap = new HashMap<>();
                    clientMap.put("id", application.getClient().getId());
                    clientMap.put("clientName", application.getClient().getClientName());
                    appMap.put("client", clientMap);
                    return appMap;
                })
                .collect(Collectors.toList());
            return ResponseEntity.ok(appMaps);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to fetch applications");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }
}