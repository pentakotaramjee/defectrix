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

    // Tab access permissions
    @Column(name = "can_access_clients", nullable = false)
    private Boolean canAccessClients = false;

    @Column(name = "can_access_applications", nullable = false)
    private Boolean canAccessApplications = false;

    @Column(name = "can_access_test_plans", nullable = false)
    private Boolean canAccessTestPlans = false;

    @Column(name = "can_access_vapt_reports", nullable = false)
    private Boolean canAccessVaptReports = false;

    @Column(name = "can_view_only_vapt_reports", nullable = false)
    private Boolean canViewOnlyVaptReports = false;

    @Column(name = "can_access_defects", nullable = false)
    private Boolean canAccessDefects = false;

    @Column(name = "can_access_user_management", nullable = false)
    private Boolean canAccessUserManagement = false;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_client_access",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "client_id")
    )
    private List<Client> accessibleClients = new ArrayList<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_application_access",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "application_id")
    )
    private List<Application> accessibleApplications = new ArrayList<>();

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

        // Set permissions based on role
        setPermissionsByRole(role);

        this.accessibleClients = new ArrayList<>();
        this.accessibleApplications = new ArrayList<>();
    }

    private void setPermissionsByRole(Role role) {
        // Reset all permissions to false first
        this.canViewClients = false;
        this.canDownloadClientReports = false;
        this.canPrepareReports = false;
        this.canEditReports = false;
        this.canDownloadReports = false;
        this.canAddClientApplications = false;
        this.canAccessClients = false;
        this.canAccessApplications = false;
        this.canAccessTestPlans = false;
        this.canAccessVaptReports = false;
        this.canViewOnlyVaptReports = false;
        this.canAccessDefects = false;
        this.canAccessUserManagement = false;

        switch (role) {
            case ADMIN:
                // Admin has all permissions
                this.canViewClients = true;
                this.canDownloadClientReports = true;
                this.canPrepareReports = true;
                this.canEditReports = true;
                this.canDownloadReports = true;
                this.canAddClientApplications = true;
                this.canAccessClients = true;
                this.canAccessApplications = true;
                this.canAccessTestPlans = true;
                this.canAccessVaptReports = true;
                this.canViewOnlyVaptReports = true;
                this.canAccessDefects = true;
                this.canAccessUserManagement = true;
                break;
            case MANAGER:
                // Manager has view-only access to VAPT Reports for assigned projects, plus access to Defects and Applications
                this.canViewClients = false;
                this.canDownloadClientReports = false;
                this.canPrepareReports = false;
                this.canEditReports = false;
                this.canDownloadReports = false; // View-only, no downloads
                this.canAddClientApplications = false;
                this.canAccessClients = false;
                this.canAccessApplications = true;
                this.canAccessTestPlans = false;
                this.canAccessVaptReports = true; // Tab access for view-only
                this.canViewOnlyVaptReports = true; // View-only access
                this.canAccessDefects = true;
                this.canAccessUserManagement = false;
                break;
            case DEVELOPER:
                // Developer has view-only access to VAPT Reports for assigned projects
                this.canViewClients = false;
                this.canDownloadClientReports = false;
                this.canPrepareReports = false;
                this.canEditReports = false;
                this.canDownloadReports = false;
                this.canAddClientApplications = false;
                this.canAccessClients = false;
                this.canAccessApplications = false;
                this.canAccessTestPlans = false;
                this.canAccessVaptReports = true; // Tab access for view-only
                this.canViewOnlyVaptReports = true; // Only VAPT reports view-only
                this.canAccessDefects = false;
                this.canAccessUserManagement = false;
                break;
        }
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

    public Boolean getCanAccessClients() {
        return canAccessClients;
    }

    public void setCanAccessClients(Boolean canAccessClients) {
        this.canAccessClients = canAccessClients;
    }

    public Boolean getCanAccessApplications() {
        return canAccessApplications;
    }

    public void setCanAccessApplications(Boolean canAccessApplications) {
        this.canAccessApplications = canAccessApplications;
    }

    public Boolean getCanAccessTestPlans() {
        return canAccessTestPlans;
    }

    public void setCanAccessTestPlans(Boolean canAccessTestPlans) {
        this.canAccessTestPlans = canAccessTestPlans;
    }

    public Boolean getCanAccessVaptReports() {
        return canAccessVaptReports;
    }

    public void setCanAccessVaptReports(Boolean canAccessVaptReports) {
        this.canAccessVaptReports = canAccessVaptReports;
    }

    public Boolean getCanViewOnlyVaptReports() {
        return canViewOnlyVaptReports;
    }

    public void setCanViewOnlyVaptReports(Boolean canViewOnlyVaptReports) {
        this.canViewOnlyVaptReports = canViewOnlyVaptReports;
    }

    public Boolean getCanAccessDefects() {
        return canAccessDefects;
    }

    public void setCanAccessDefects(Boolean canAccessDefects) {
        this.canAccessDefects = canAccessDefects;
    }

    public Boolean getCanAccessUserManagement() {
        return canAccessUserManagement;
    }

    public void setCanAccessUserManagement(Boolean canAccessUserManagement) {
        this.canAccessUserManagement = canAccessUserManagement;
    }

    public List<Application> getAccessibleApplications() {
        return accessibleApplications;
    }

    public void setAccessibleApplications(List<Application> accessibleApplications) {
        this.accessibleApplications = accessibleApplications;
    }
}