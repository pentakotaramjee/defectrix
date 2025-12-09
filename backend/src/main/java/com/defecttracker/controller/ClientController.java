package com.defecttracker.controller;

import com.defecttracker.entity.Client;
import com.defecttracker.entity.User;
import com.defecttracker.repository.UserRepository;
import com.defecttracker.service.AuthService;
import com.defecttracker.service.ClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/clients")
@CrossOrigin(origins = "*")
public class ClientController {

    @Autowired
    private ClientService clientService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthService authService;

    @PostMapping
    public ResponseEntity<Client> createClient(@RequestBody Client client) {
        Client createdClient = clientService.createClient(client);
        return ResponseEntity.ok(createdClient);
    }

    @PostMapping("/bulk")
    public ResponseEntity<?> bulkCreateClients(@RequestBody List<Client> clients) {
        try {
            List<Client> createdClients = clientService.bulkCreateClients(clients);
            return ResponseEntity.ok(createdClients);
        } catch (IllegalArgumentException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    @GetMapping
    public ResponseEntity<List<Client>> getAllClients() {
        // Check if current user has access to clients
        User currentUser = authService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(401).build();
        }

        // Allow access if user can access clients OR can view VAPT reports (for assigned projects)
        if (!currentUser.getCanAccessClients() && !currentUser.getCanViewOnlyVaptReports()) {
            return ResponseEntity.status(403).build();
        }

        List<Client> clients = clientService.getAllClients();

        // Filter to only accessible clients for non-admin users
        if (currentUser.getRole() != User.Role.ADMIN) {
            List<Long> accessibleClientIds = currentUser.getAccessibleClients().stream()
                    .map(Client::getId)
                    .collect(Collectors.toList());
            clients = clients.stream()
                    .filter(client -> accessibleClientIds.contains(client.getId()))
                    .collect(Collectors.toList());
        }

        return ResponseEntity.ok(clients);
    }

    @GetMapping("/paged")
    public ResponseEntity<Page<Client>> getClients(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Client> clients = clientService.getClients(pageable);
        return ResponseEntity.ok(clients);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Client> getClientById(@PathVariable Long id) {
        return clientService.getClientById(id)
                .map(client -> ResponseEntity.ok(client))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Client> updateClient(@PathVariable Long id, @RequestBody Client client) {
        // Check if current user has access to clients
        User currentUser = authService.getCurrentUser();
        if (currentUser == null || !currentUser.getCanAccessClients()) {
            return ResponseEntity.status(403).build();
        }

        try {
            Client updatedClient = clientService.updateClient(id, client);
            return ResponseEntity.ok(updatedClient);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteClient(@PathVariable Long id) {
        // Check if current user has access to clients
        User currentUser = authService.getCurrentUser();
        if (currentUser == null || !currentUser.getCanAccessClients()) {
            return ResponseEntity.status(403).build();
        }

        clientService.deleteClient(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<List<Client>> searchClients(@RequestParam String query) {
        List<Client> clients = clientService.searchClients(query);
        return ResponseEntity.ok(clients);
    }

    @GetMapping("/{id}/stats")
    public ResponseEntity<Map<String, Object>> getClientStats(@PathVariable Long id) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalApplications", 0); // Would need to implement
        stats.put("totalDefects", clientService.countOpenDefectsByClient(id));
        stats.put("openDefects", clientService.countOpenDefectsByClient(id));
        return ResponseEntity.ok(stats);
    }
}
