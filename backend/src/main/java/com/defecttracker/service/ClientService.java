
package com.defecttracker.service;

import com.defecttracker.entity.Client;
import com.defecttracker.repository.ClientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

@Service
public class ClientService {

    @Autowired
    private ClientRepository clientRepository;

    @Transactional
    public Client createClient(Client client) {
        // Admin user is the only user, no need to set addedBy

        return clientRepository.save(client);
    }

    public List<Client> getAllClients() {
        return clientRepository.findAll();
    }

    public Page<Client> getClients(Pageable pageable) {
        return clientRepository.findAll(pageable);
    }

    public Optional<Client> getClientById(Long id) {
        return clientRepository.findById(id);
    }

    public Client updateClient(Long id, Client clientDetails) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found"));

        // Update all editable fields
        if (clientDetails.getClientName() != null) {
            client.setClientName(clientDetails.getClientName());
        }
        if (clientDetails.getEmail() != null) {
            client.setEmail(clientDetails.getEmail());
        }
        if (clientDetails.getContactNumber() != null) {
            client.setContactNumber(clientDetails.getContactNumber());
        }
        if (clientDetails.getManager() != null) {
            client.setManager(clientDetails.getManager());
        }
        if (clientDetails.getCompanyName() != null) {
            client.setCompanyName(clientDetails.getCompanyName());
        }
        if (clientDetails.getDescription() != null) {
            client.setDescription(clientDetails.getDescription());
        }

        return clientRepository.save(client);
    }

    public void deleteClient(Long id) {
        clientRepository.deleteById(id);
    }

    public List<Client> searchClients(String search) {
        return clientRepository.searchClients(search);
    }

    public long countTotalClients() {
        return clientRepository.countTotalClients();
    }

    public long countOpenDefectsByClient(Long clientId) {
        return clientRepository.countOpenDefectsByClient(clientId);
    }

    @Transactional
    public List<Client> bulkCreateClients(List<Client> clients) {
        List<Client> savedClients = new ArrayList<>();

        for (Client client : clients) {
            // Basic validation
            if (client.getClientName() == null || client.getClientName().trim().isEmpty()) {
                throw new IllegalArgumentException("Client name is required for all clients");
            }
            if (client.getEmail() == null || client.getEmail().trim().isEmpty()) {
                throw new IllegalArgumentException("Email is required for all clients");
            }

            // Allow duplicates - no email uniqueness check
            savedClients.add(clientRepository.save(client));
        }

        return savedClients;
    }
}
