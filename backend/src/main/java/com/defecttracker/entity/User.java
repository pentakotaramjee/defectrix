package com.defecttracker.entity;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Permissions
    @Column(name = "can_view_clients", nullable = false)
    private Boolean canViewClients = false;

    @Column(name = "can_download_client_reports", nullable = false)
    private Boolean canDownloadClientReports = false;

    @Column(name = "can_prepare_reports", nullable = false)
    private Boolean canPrepareReports = false;

    @Column(name = "can_edit_reports", nullable = false)
    private Boolean canEditReports = false;

    @Column(name = "can_download_reports", nullable = false)
    private Boolean canDownloadReports = false;

    @Column(name = "can_add_client_applications", nullable = false)
    private Boolean canAddClientApplications = false;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_client_access",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "client_id")
    )
    private List<Client> accessibleClients = new ArrayList<>();

    public enum Role {
        ADMIN, MANAGER, DEVELOPER
    }

    // Default constructor
    public User() {}

    // Constructor with fields
    public User(String username, String email, String passwordHash, Role role, String firstName, String lastName) {
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.firstName = firstName;
        this.lastName = lastName;
        this.isActive = true;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        // Default permissions
        this.canViewClients = false;
        this.canDownloadClientReports = false;
        this.canPrepareReports = false;
        this.canEditReports = false;
        this.canDownloadReports = false;
        this.canAddClientApplications = false;
        this.accessibleClients = new ArrayList<>();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Boolean getCanViewClients() {
        return canViewClients;
    }

    public void setCanViewClients(Boolean canViewClients) {
        this.canViewClients = canViewClients;
    }

    public Boolean getCanDownloadClientReports() {
        return canDownloadClientReports;
    }

    public void setCanDownloadClientReports(Boolean canDownloadClientReports) {
        this.canDownloadClientReports = canDownloadClientReports;
    }

    public Boolean getCanPrepareReports() {
        return canPrepareReports;
    }

    public void setCanPrepareReports(Boolean canPrepareReports) {
        this.canPrepareReports = canPrepareReports;
    }

    public Boolean getCanEditReports() {
        return canEditReports;
    }

    public void setCanEditReports(Boolean canEditReports) {
        this.canEditReports = canEditReports;
    }

    public Boolean getCanDownloadReports() {
        return canDownloadReports;
    }

    public void setCanDownloadReports(Boolean canDownloadReports) {
        this.canDownloadReports = canDownloadReports;
    }

    public Boolean getCanAddClientApplications() {
        return canAddClientApplications;
    }

    public void setCanAddClientApplications(Boolean canAddClientApplications) {
        this.canAddClientApplications = canAddClientApplications;
    }

    public List<Client> getAccessibleClients() {
        return accessibleClients;
    }

    public void setAccessibleClients(List<Client> accessibleClients) {
        this.accessibleClients = accessibleClients;
    }
}