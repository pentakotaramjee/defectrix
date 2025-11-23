package com.defecttracker.service;

import com.defecttracker.entity.Application;
import com.defecttracker.repository.ApplicationRepository;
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
public class ApplicationService {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Transactional
    public Application createApplication(Application application) {
        // Admin user is the only user, no need to set addedBy

        // Validate that client exists
        if (application.getClient() == null || application.getClient().getId() == null) {
            throw new RuntimeException("Client is required for application creation");
        }

        // Check if client exists
        if (!clientRepository.existsById(application.getClient().getId())) {
            throw new RuntimeException("Client not found with id: " + application.getClient().getId());
        }

        return applicationRepository.save(application);
    }

    public List<Application> getAllApplications() {
        return applicationRepository.findAll();
    }

    public Page<Application> getApplications(Pageable pageable) {
        return applicationRepository.findAll(pageable);
    }

    public List<Application> getApplicationsByClient(Long clientId) {
        return applicationRepository.findByClientId(clientId);
    }

    public Optional<Application> getApplicationById(Long id) {
        return applicationRepository.findById(id);
    }

    public Application updateApplication(Long id, Application applicationDetails) {
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found"));

        application.setApplicationName(applicationDetails.getApplicationName());
        application.setClient(applicationDetails.getClient());
        application.setEnvironment(applicationDetails.getEnvironment());
        application.setTechnologyStack(applicationDetails.getTechnologyStack());

        return applicationRepository.save(application);
    }

    public void deleteApplication(Long id) {
        applicationRepository.deleteById(id);
    }

    public List<Application> searchApplicationsByClient(Long clientId, String search) {
        return applicationRepository.searchApplicationsByClient(clientId, search);
    }

    public long countTotalApplications() {
        return applicationRepository.countTotalApplications();
    }

    public long countApplicationsByClient(Long clientId) {
        return applicationRepository.countApplicationsByClient(clientId);
    }

    @Transactional
    public List<Application> bulkCreateApplications(List<Application> applications) {
        List<Application> savedApplications = new ArrayList<>();

        for (Application application : applications) {
            // Basic validation
            if (application.getApplicationName() == null || application.getApplicationName().trim().isEmpty()) {
                throw new IllegalArgumentException("Application name is required for all applications");
            }
            if (application.getClient() == null || application.getClient().getId() == null) {
                throw new IllegalArgumentException("Client is required for all applications");
            }

            // Check if client exists
            if (!clientRepository.existsById(application.getClient().getId())) {
                throw new IllegalArgumentException("Client not found with id: " + application.getClient().getId());
            }

            // Allow duplicates - no uniqueness check for applications
            savedApplications.add(applicationRepository.save(application));
        }

        return savedApplications;
    }
}
