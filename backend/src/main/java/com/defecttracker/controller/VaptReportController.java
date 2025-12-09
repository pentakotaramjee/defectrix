package com.defecttracker.controller;

import com.defecttracker.entity.*;
import com.defecttracker.service.AuthService;
import com.defecttracker.service.VaptReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.Resource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/vapt-reports")
@CrossOrigin(origins = "*")
public class VaptReportController {

    @Autowired
    private VaptReportService vaptReportService;


    @Autowired
    private AuthService authService;


    @PostMapping("/initialize")
    public ResponseEntity<Map<String, Object>> initializeVaptReport(@RequestBody Map<String, Object> request) {
        try {
            Long clientId = ((Number) request.get("clientId")).longValue();
            Long applicationId = ((Number) request.get("applicationId")).longValue();
            @SuppressWarnings("unchecked")
            List<Number> rawTestPlanIds = (List<Number>) request.get("selectedTestPlanIds");
            List<Long> selectedTestPlanIds = rawTestPlanIds.stream()
                    .map(Number::longValue)
                    .collect(java.util.stream.Collectors.toList());

        System.out.println("Initializing VAPT report for client: " + clientId + ", application: " + applicationId);
        System.out.println("Selected test plan IDs: " + selectedTestPlanIds);

        // Admin user is the only user, no need to pass currentUser
        VaptReport vaptReport = vaptReportService.getOrCreateVaptReport(clientId, applicationId, selectedTestPlanIds, null);

        System.out.println("VAPT report created/loaded with ID: " + vaptReport.getId());

        // Fetch test cases immediately after report creation/loading to ensure they're available
        List<VaptTestCase> testCases = vaptReportService.getVaptTestCases(vaptReport.getId());
        System.out.println("Fetched " + testCases.size() + " test cases for report ID: " + vaptReport.getId());

        if (testCases.isEmpty()) {
            System.err.println("WARNING: No test cases were created for report ID: " + vaptReport.getId());
        }

        // Force initialization of lazy-loaded testPlan objects to avoid serialization issues
        for (VaptTestCase testCase : testCases) {
            if (testCase.getTestPlan() != null) {
                // Create a detached copy of the testPlan to avoid Hibernate proxy serialization issues
                TestPlan detachedTestPlan = new TestPlan();
                detachedTestPlan.setId(testCase.getTestPlan().getId());
                detachedTestPlan.setVulnerabilityName(testCase.getTestPlan().getVulnerabilityName());
                detachedTestPlan.setSeverity(testCase.getTestPlan().getSeverity());
                detachedTestPlan.setDescription(testCase.getTestPlan().getDescription());
                detachedTestPlan.setTestProcedure(testCase.getTestPlan().getTestProcedure());
                detachedTestPlan.setTestCaseId(testCase.getTestPlan().getTestCaseId());
                detachedTestPlan.setCreatedAt(testCase.getTestPlan().getCreatedAt());
                detachedTestPlan.setUpdatedAt(testCase.getTestPlan().getUpdatedAt());
                // Replace the proxy with the detached copy
                testCase.setTestPlan(detachedTestPlan);
            }
        }

        // Also detach the VaptReport to avoid any proxy issues
        VaptReport detachedReport = new VaptReport();
        detachedReport.setId(vaptReport.getId());
        detachedReport.setReportName(vaptReport.getReportName());
        detachedReport.setStatus(vaptReport.getStatus());
        detachedReport.setAssessmentDate(vaptReport.getAssessmentDate());
        detachedReport.setExpiryDate(vaptReport.getExpiryDate());
        detachedReport.setReportVersion(vaptReport.getReportVersion());
        detachedReport.setPreparedBy(vaptReport.getPreparedBy());
        detachedReport.setReviewedBy(vaptReport.getReviewedBy());
        detachedReport.setSubmittedTo(vaptReport.getSubmittedTo());
        detachedReport.setObjective(vaptReport.getObjective());
        detachedReport.setScope(vaptReport.getScope());
        detachedReport.setApproach(vaptReport.getApproach());
        detachedReport.setKeyHighlights(vaptReport.getKeyHighlights());
        detachedReport.setAssetType(vaptReport.getAssetType());
        detachedReport.setUrls(vaptReport.getUrls());
        detachedReport.setStartDate(vaptReport.getStartDate());
        detachedReport.setEndDate(vaptReport.getEndDate());
        detachedReport.setTesters(vaptReport.getTesters());
        detachedReport.setCriticalCount(vaptReport.getCriticalCount());
        detachedReport.setHighCount(vaptReport.getHighCount());
        detachedReport.setMediumCount(vaptReport.getMediumCount());
        detachedReport.setLowCount(vaptReport.getLowCount());
        detachedReport.setInfoCount(vaptReport.getInfoCount());
        detachedReport.setRecommendations(vaptReport.getRecommendations());
        detachedReport.setNextSteps(vaptReport.getNextSteps());
        detachedReport.setApprovedBy(vaptReport.getApprovedBy());
        detachedReport.setOverallRisk(vaptReport.getOverallRisk());
        detachedReport.setPostureLevel(vaptReport.getPostureLevel());
        detachedReport.setTotalDays(vaptReport.getTotalDays());
        detachedReport.setCreatedAt(vaptReport.getCreatedAt());
        detachedReport.setUpdatedAt(vaptReport.getUpdatedAt());

        // Detach client and application if they exist
        if (vaptReport.getClient() != null) {
            Client detachedClient = new Client();
            detachedClient.setId(vaptReport.getClient().getId());
            detachedClient.setClientName(vaptReport.getClient().getClientName());
            detachedClient.setEmail(vaptReport.getClient().getEmail());
            detachedClient.setContactNumber(vaptReport.getClient().getContactNumber());
            detachedClient.setCreatedAt(vaptReport.getClient().getCreatedAt());
            detachedClient.setUpdatedAt(vaptReport.getClient().getUpdatedAt());
            detachedReport.setClient(detachedClient);
        }

        if (vaptReport.getApplication() != null) {
            Application detachedApplication = new Application();
            detachedApplication.setId(vaptReport.getApplication().getId());
            detachedApplication.setApplicationName(vaptReport.getApplication().getApplicationName());
            detachedApplication.setEnvironment(vaptReport.getApplication().getEnvironment());
            detachedApplication.setTechnologyStack(vaptReport.getApplication().getTechnologyStack());
            detachedApplication.setCreatedAt(vaptReport.getApplication().getCreatedAt());
            detachedApplication.setUpdatedAt(vaptReport.getApplication().getUpdatedAt());
            detachedReport.setApplication(detachedApplication);
        }

        // Return both report and test cases in the response
        Map<String, Object> response = new HashMap<>();
        response.put("report", detachedReport);
        response.put("testCases", testCases);
        response.put("isExisting", vaptReport.getStatus() != VaptReport.Status.INITIALIZED); // Indicate if this is an existing report

        return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error initializing VAPT report: " + e.getMessage());
            e.printStackTrace();
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @GetMapping("/{reportId}/test-cases")
    public ResponseEntity<List<VaptTestCase>> getVaptTestCases(@PathVariable Long reportId) {
        System.out.println("Fetching test cases for report ID: " + reportId);
        try {
            List<VaptTestCase> testCases = vaptReportService.getVaptTestCases(reportId);
            System.out.println("Found " + testCases.size() + " test cases for report ID: " + reportId);

            // Force initialization of lazy-loaded testPlan objects to avoid serialization issues
            for (VaptTestCase testCase : testCases) {
                if (testCase.getTestPlan() != null) {
                    // Create a detached copy of the testPlan to avoid Hibernate proxy serialization issues
                    TestPlan detachedTestPlan = new TestPlan();
                    detachedTestPlan.setId(testCase.getTestPlan().getId());
                    detachedTestPlan.setVulnerabilityName(testCase.getTestPlan().getVulnerabilityName());
                    detachedTestPlan.setSeverity(testCase.getTestPlan().getSeverity());
                    detachedTestPlan.setDescription(testCase.getTestPlan().getDescription());
                    detachedTestPlan.setTestProcedure(testCase.getTestPlan().getTestProcedure());
                    detachedTestPlan.setRemediation(testCase.getTestPlan().getRemediation());
                    detachedTestPlan.setTestCaseId(testCase.getTestPlan().getTestCaseId());
                    detachedTestPlan.setCreatedAt(testCase.getTestPlan().getCreatedAt());
                    detachedTestPlan.setUpdatedAt(testCase.getTestPlan().getUpdatedAt());
                    // Replace the proxy with the detached copy
                    testCase.setTestPlan(detachedTestPlan);
                }
            }

            // Ensure we return the most current data from database
            return ResponseEntity.ok(testCases);
        } catch (Exception e) {
            System.err.println("Error fetching test cases for report ID: " + reportId + " - " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @PutMapping("/test-cases/{testCaseId}")
    public ResponseEntity<Object> updateVaptTestCase(@PathVariable Long testCaseId, @RequestBody Map<String, Object> request) {
        try {
            // Check user permissions - only ADMIN can modify test cases
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Access denied. You do not have permission to modify test cases.");
                return ResponseEntity.status(403).body(errorResponse);
            }

            // Check if report is expired before allowing updates
            VaptTestCase existingTestCase = vaptReportService.getVaptTestCaseRepository().findById(testCaseId)
                    .orElseThrow(() -> new RuntimeException("VAPT test case not found"));

            if (vaptReportService.isReportExpired(existingTestCase.getVaptReport())) {
                throw new RuntimeException("Cannot update test case: Report has expired");
            }

            String statusStr = (String) request.get("status");
            // Remove status parameter - backend will determine based on vulnerabilityStatus
            VaptTestCase.Status status = null; // Let backend determine
            String findings = (String) request.get("findings");
            String description = (String) request.get("description");
            String testProcedure = (String) request.get("testProcedure");
            TestPlan.Severity severity = request.get("severity") != null ? TestPlan.Severity.valueOf((String) request.get("severity")) : null;
            VaptTestCase.VulnerabilityStatus vulnerabilityStatus = request.get("vulnerabilityStatus") != null ? VaptTestCase.VulnerabilityStatus.valueOf((String) request.get("vulnerabilityStatus")) : VaptTestCase.VulnerabilityStatus.OPEN;

            // If statusStr indicates closed, set vulnerabilityStatus to CLOSED
            if ("closed".equalsIgnoreCase(statusStr) || "CLOSED".equals(statusStr)) {
                vulnerabilityStatus = VaptTestCase.VulnerabilityStatus.CLOSED;
            } else if ("open".equalsIgnoreCase(statusStr) || "OPEN".equals(statusStr)) {
                vulnerabilityStatus = VaptTestCase.VulnerabilityStatus.OPEN;
            }

            // Admin user is the only user, no need to pass currentUser
            VaptTestCase updatedTestCase = vaptReportService.updateVaptTestCase(testCaseId, status, findings, description, testProcedure, severity, vulnerabilityStatus, null);

            // Update report status to IN_PROGRESS if not already completed
            VaptReport report = updatedTestCase.getVaptReport();
            if (report.getStatus() == VaptReport.Status.INITIALIZED) {
                report.setStatus(VaptReport.Status.IN_PROGRESS);
                vaptReportService.updateReportConfig(report.getId(), new HashMap<>());
            }

            // Force initialization of lazy-loaded testPlan object to avoid serialization issues
            if (updatedTestCase.getTestPlan() != null) {
                // Create a detached copy of the testPlan to avoid Hibernate proxy serialization issues
                TestPlan detachedTestPlan = new TestPlan();
                detachedTestPlan.setId(updatedTestCase.getTestPlan().getId());
                detachedTestPlan.setVulnerabilityName(updatedTestCase.getTestPlan().getVulnerabilityName());
                detachedTestPlan.setSeverity(updatedTestCase.getTestPlan().getSeverity());
                detachedTestPlan.setDescription(updatedTestCase.getTestPlan().getDescription());
                detachedTestPlan.setTestProcedure(updatedTestCase.getTestPlan().getTestProcedure());
                detachedTestPlan.setRemediation(updatedTestCase.getTestPlan().getRemediation());
                detachedTestPlan.setTestCaseId(updatedTestCase.getTestPlan().getTestCaseId());
                detachedTestPlan.setCreatedAt(updatedTestCase.getTestPlan().getCreatedAt());
                detachedTestPlan.setUpdatedAt(updatedTestCase.getTestPlan().getUpdatedAt());
                // Replace the proxy with the detached copy
                updatedTestCase.setTestPlan(detachedTestPlan);
            }

            // Return updated test case with current database state
            return ResponseEntity.ok(updatedTestCase);
        } catch (Exception e) {
            System.err.println("Error updating VAPT test case " + testCaseId + ": " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/test-cases/{testCaseId}/pocs")
    public ResponseEntity<Object> uploadPoc(@PathVariable Long testCaseId, @RequestParam(value = "file", required = false) MultipartFile file, @RequestParam(value = "description", required = false) String description) throws IOException {
        // Check user permissions - only ADMIN can upload POCs
        User currentUser = authService.getCurrentUser();
        if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
            return ResponseEntity.status(403).build();
        }

        String fileName = null;
        String relativePath = null;

        if (file != null) {
            // Validate file type
            String contentType = file.getContentType();
            if (contentType == null ||
                (!contentType.startsWith("image/") &&
                 !contentType.equals("application/pdf") &&
                 !contentType.equals("application/msword") &&
                 !contentType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))) {
                return ResponseEntity.badRequest().build();
            }
            // Save file to uploads directory (cross-platform)
            String uploadDir = System.getProperty("user.dir") + "/uploads/vapt-pocs/";
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
            Path filePath = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), filePath);

            relativePath = uploadDir + fileName;
        }

        // Admin user is the only user, no need to pass currentUser
        VaptPoc poc = vaptReportService.addPoc(testCaseId, file != null ? file.getOriginalFilename() : null, relativePath, description, null, null);

        return ResponseEntity.ok(poc);
    }

    @PutMapping("/pocs/{pocId}")
    public ResponseEntity<Object> updatePoc(@PathVariable Long pocId, @RequestBody Map<String, String> request) {
        // Check user permissions - only ADMIN can update POCs
        User currentUser = authService.getCurrentUser();
        if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Access denied. You do not have permission to update POCs.");
            return ResponseEntity.status(403).body(errorResponse);
        }

        String description = request.get("description");
        VaptPoc updatedPoc = vaptReportService.updatePoc(pocId, description, currentUser);

        return ResponseEntity.ok(updatedPoc);
    }

    @GetMapping("/test-cases/{testCaseId}/pocs")
    public ResponseEntity<List<VaptPoc>> getPocs(@PathVariable Long testCaseId) {
        // Check permissions for MANAGER/DEVELOPER access
        User currentUser = authService.getCurrentUser();
        if (currentUser != null && currentUser.getRole() != User.Role.ADMIN) {
            if (!currentUser.getCanViewOnlyVaptReports()) {
                return ResponseEntity.status(403).build();
            }
            // Check if user has access to this test case's report application
            VaptTestCase testCase = vaptReportService.getVaptTestCaseRepository().findById(testCaseId).orElse(null);
            if (testCase != null) {
                List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                        .map(Application::getId)
                        .collect(java.util.stream.Collectors.toList());
                if (!accessibleApplicationIds.contains(testCase.getVaptReport().getApplication().getId())) {
                    return ResponseEntity.status(403).build();
                }
            }
        }

        List<VaptPoc> pocs = vaptReportService.getPocs(testCaseId);
        return ResponseEntity.ok(pocs);
    }

    @DeleteMapping("/pocs/{pocId}")
    public ResponseEntity<Object> deletePoc(@PathVariable Long pocId) {
        // Check user permissions - only ADMIN can delete POCs
        User currentUser = authService.getCurrentUser();
        if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Access denied. You do not have permission to delete POCs.");
            return ResponseEntity.status(403).body(errorResponse);
        }

        vaptReportService.deletePoc(pocId, currentUser);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/test-cases/{testCaseId}")
    public ResponseEntity<?> deleteTestCase(@PathVariable Long testCaseId) {
        try {
            // Check user permissions - only ADMIN can delete test cases
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Access denied. You do not have permission to delete test cases.");
                return ResponseEntity.status(403).body(errorResponse);
            }

            // Check if report is expired before allowing deletion
            VaptTestCase existingTestCase = vaptReportService.getVaptTestCaseRepository().findById(testCaseId)
                    .orElseThrow(() -> new RuntimeException("VAPT test case not found"));

            if (vaptReportService.isReportExpired(existingTestCase.getVaptReport())) {
                throw new RuntimeException("Cannot delete test case: Report has expired");
            }

            vaptReportService.deleteTestCase(testCaseId, currentUser);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            System.err.println("Error deleting VAPT test case " + testCaseId + ": " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/{reportId}/generate")
    public ResponseEntity<Map<String, String>> generateReport(@PathVariable Long reportId) {
        try {
            // Check user permissions - only ADMIN can generate reports
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("message", "Access denied. You do not have permission to generate reports.");
                return ResponseEntity.status(403).body(errorResponse);
            }

            System.out.println("Starting report generation for report ID: " + reportId);

            // Check if report exists
            VaptReport report = vaptReportService.getVaptReportById(reportId)
                    .orElseThrow(() -> new RuntimeException("VAPT report not found"));
            System.out.println("Report found: " + report.getId());

            // Check if report is expired
            if (vaptReportService.isReportExpired(report)) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("message", "Cannot generate report: Report has expired");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Validate that all selected test cases have required fields filled
            List<VaptTestCase> testCases = vaptReportService.getVaptTestCases(reportId);
            List<String> validationErrors = new java.util.ArrayList<>();

            for (VaptTestCase testCase : testCases) {
                if (testCase.getDescription() == null || testCase.getDescription().trim().isEmpty()) {
                    validationErrors.add("Test case '" + testCase.getTestPlan().getVulnerabilityName() + "' is missing description");
                }
                if (testCase.getTestProcedure() == null || testCase.getTestProcedure().trim().isEmpty()) {
                    validationErrors.add("Test case '" + testCase.getTestPlan().getVulnerabilityName() + "' is missing test procedure");
                }
            }

            if (!validationErrors.isEmpty()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("message", "Validation failed: " + String.join("; ", validationErrors));
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Update report counts before generating report - with error handling
            try {
                vaptReportService.updateReportCounts(reportId);
            } catch (Exception countUpdateError) {
                System.err.println("Warning: Failed to update report counts during generation: " + countUpdateError.getMessage());
                // Continue with report generation even if count update fails
            }

            // Update report status to COMPLETED
            try {
                report.setStatus(VaptReport.Status.COMPLETED);
                vaptReportService.updateReportConfig(reportId, new HashMap<>()); // Save status change
            } catch (Exception statusUpdateError) {
                System.err.println("Warning: Failed to update report status: " + statusUpdateError.getMessage());
                // Continue with report generation
            }


            // Generate HTML report
            try {
                System.out.println("Generating HTML report for report ID: " + reportId);
                String htmlUrl = vaptReportService.generateHtmlReport(reportId);
                System.out.println("HTML report generated: " + htmlUrl);
            } catch (Exception e) {
                System.err.println("Error generating HTML report: " + e.getMessage());
                e.printStackTrace();
                throw e; // HTML is required, so fail if it doesn't generate
            }

            Map<String, String> response = new HashMap<>();
            response.put("message", "Report generation completed successfully");
            response.put("htmlUrl", "/api/vapt-reports/view/" + reportId + "/html");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error generating report: " + e.getMessage());
            e.printStackTrace();
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", "Failed to generate report: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }


    @GetMapping("/download/{reportId}/docx")
    public ResponseEntity<Resource> downloadDocxReport(@PathVariable Long reportId) {
        try {
            // Check permissions
            User currentUser = authService.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).build();
            }

            // Check if user can download reports
            if (!currentUser.getCanDownloadReports()) {
                return ResponseEntity.status(403).build();
            }

            // Check if report's application is accessible
            VaptReport report = vaptReportService.getVaptReportById(reportId).orElse(null);
            if (report == null) {
                return ResponseEntity.notFound().build();
            }

            if (currentUser.getRole() != User.Role.ADMIN) {
                List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                        .map(Application::getId)
                        .collect(java.util.stream.Collectors.toList());
                if (!accessibleApplicationIds.contains(report.getApplication().getId())) {
                    return ResponseEntity.status(403).build();
                }
            }

            String reportsDir = System.getProperty("user.dir") + "/reports/";
            String fileName = "vapt-report-" + reportId + ".docx";
            Path filePath = Paths.get(reportsDir, fileName);

            // Always regenerate to avoid stale reports
            vaptReportService.generateDocxReport(reportId);

            Resource resource = new FileSystemResource(filePath);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/download/{reportId}/pdf")
    public ResponseEntity<Resource> downloadPdfReport(@PathVariable Long reportId) {
        try {
            // Check permissions
            User currentUser = authService.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).build();
            }

            // Check if user can download reports
            if (!currentUser.getCanDownloadReports()) {
                return ResponseEntity.status(403).build();
            }

            // Check if report's application is accessible
            VaptReport report = vaptReportService.getVaptReportById(reportId).orElse(null);
            if (report == null) {
                return ResponseEntity.notFound().build();
            }

            if (currentUser.getRole() != User.Role.ADMIN) {
                List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                        .map(Application::getId)
                        .collect(java.util.stream.Collectors.toList());
                if (!accessibleApplicationIds.contains(report.getApplication().getId())) {
                    return ResponseEntity.status(403).build();
                }
            }

            String reportsDir = System.getProperty("user.dir") + "/reports/";
            String fileName = "vapt-report-" + reportId + ".pdf";
            Path filePath = Paths.get(reportsDir, fileName);

            // Check if file exists, if not generate it
            if (!Files.exists(filePath)) {
                System.out.println("PDF file does not exist, generating...");
                vaptReportService.generatePdfReport(reportId);
            }

            // Double check file exists after generation
            if (!Files.exists(filePath)) {
                System.err.println("PDF file still does not exist after generation attempt");
                return ResponseEntity.notFound().build();
            }

            Resource resource = new FileSystemResource(filePath);

            // Verify file size
            long fileSize = Files.size(filePath);
            System.out.println("PDF file size: " + fileSize + " bytes");

            if (fileSize == 0) {
                System.err.println("PDF file exists but is empty");
                return ResponseEntity.internalServerError().build();
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .body(resource);
        } catch (Exception e) {
            System.err.println("Error downloading PDF: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/download/{reportId}/html")
    public ResponseEntity<String> downloadHtmlReport(@PathVariable Long reportId) {
        try {
            // Check permissions
            User currentUser = authService.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).build();
            }

            // Check if user can download reports (for MANAGER/DEVELOPER, they can only view, not download)
            if (currentUser.getRole() != User.Role.ADMIN && !currentUser.getCanDownloadReports()) {
                return ResponseEntity.status(403).build();
            }

            // Get report details for filename and access check
            VaptReport report = vaptReportService.getVaptReportById(reportId)
                    .orElseThrow(() -> new RuntimeException("VAPT report not found"));

            // Check if report's application is accessible
            if (currentUser.getRole() != User.Role.ADMIN) {
                // MANAGER and DEVELOPER roles need canViewOnlyVaptReports permission
                if (!currentUser.getCanViewOnlyVaptReports()) {
                    return ResponseEntity.status(403).build();
                }
                List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                        .map(Application::getId)
                        .collect(java.util.stream.Collectors.toList());
                if (!accessibleApplicationIds.contains(report.getApplication().getId())) {
                    return ResponseEntity.status(403).build();
                }
            }

            String reportsDir = System.getProperty("user.dir") + "/reports/";
            String fileName = "vapt-report-" + reportId + ".html";
            Path filePath = Paths.get(reportsDir, fileName);

            // Always regenerate HTML report to ensure latest data
            System.out.println("Regenerating HTML report for download...");
            vaptReportService.generateHtmlReport(reportId);

            // Double check file exists after generation
            if (!Files.exists(filePath)) {
                System.err.println("HTML file still does not exist after generation attempt");
                return ResponseEntity.notFound().build();
            }

            // Read the HTML content
            String htmlContent = new String(Files.readAllBytes(filePath), StandardCharsets.UTF_8);

            // Verify content is not empty
            if (htmlContent == null || htmlContent.trim().isEmpty()) {
                System.err.println("HTML file exists but is empty");
                return ResponseEntity.internalServerError().build();
            }

            System.out.println("HTML file size: " + htmlContent.length() + " characters");

            // Create filename with format: ClientName_VAPTREPORT_DD/MM/YYYY
            String clientName = report.getClient() != null ? report.getClient().getClientName().replaceAll("[^a-zA-Z0-9]", "_") : "Unknown";
            LocalDate reportDate = report.getAssessmentDate() != null ? report.getAssessmentDate() : LocalDate.now();
            String formattedDate = String.format("%02d/%02d/%04d", reportDate.getDayOfMonth(), reportDate.getMonthValue(), reportDate.getYear());
            String downloadFileName = clientName + "_VAPTREPORT_" + formattedDate + ".html";

            System.out.println("Download filename: " + downloadFileName);

            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_HTML)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + downloadFileName + "\"")
                    .body(htmlContent);
        } catch (Exception e) {
            System.err.println("Error downloading HTML report: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/view/{reportId}/html")
    public ResponseEntity<String> viewHtmlReport(@PathVariable Long reportId) {
        try {
            // Check permissions
            User currentUser = authService.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).build();
            }

            // Check if user can access this report's application
            VaptReport report = vaptReportService.getVaptReportById(reportId).orElse(null);
            if (report == null) {
                return ResponseEntity.notFound().build();
            }

            if (currentUser.getRole() != User.Role.ADMIN) {
                // MANAGER and DEVELOPER roles need canViewOnlyVaptReports permission
                if (!currentUser.getCanViewOnlyVaptReports()) {
                    return ResponseEntity.status(403).build();
                }
                List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                        .map(Application::getId)
                        .collect(java.util.stream.Collectors.toList());
                if (!accessibleApplicationIds.contains(report.getApplication().getId())) {
                    return ResponseEntity.status(403).build();
                }
            }

            String reportsDir = System.getProperty("user.dir") + "/reports/";
            String fileName = "vapt-report-" + reportId + ".html";
            Path filePath = Paths.get(reportsDir, fileName);

            // Always regenerate HTML report to ensure latest data
            System.out.println("Regenerating HTML report to ensure latest data...");
            vaptReportService.generateHtmlReport(reportId);

            // Double check file exists after generation
            if (!Files.exists(filePath)) {
                System.err.println("HTML file still does not exist after generation attempt");
                return ResponseEntity.notFound().build();
            }

            // Read the HTML content
            String htmlContent = new String(Files.readAllBytes(filePath), StandardCharsets.UTF_8);

            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_HTML)
                    .body(htmlContent);
        } catch (Exception e) {
            System.err.println("Error viewing HTML report: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Removed getCurrentUser method - only admin user exists


    @GetMapping("/{reportId}")
    public ResponseEntity<Map<String, Object>> getVaptReport(@PathVariable Long reportId) {
        // Check permissions
        User currentUser = authService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(401).build();
        }

        VaptReport report = vaptReportService.getVaptReportById(reportId)
                .orElseThrow(() -> new RuntimeException("VAPT report not found"));

        // Check if user can access this report's application
        if (currentUser.getRole() != User.Role.ADMIN) {
            // MANAGER and DEVELOPER roles need canViewOnlyVaptReports permission
            if (!currentUser.getCanViewOnlyVaptReports()) {
                return ResponseEntity.status(403).build();
            }
            List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                    .map(Application::getId)
                    .collect(java.util.stream.Collectors.toList());
            if (!accessibleApplicationIds.contains(report.getApplication().getId())) {
                return ResponseEntity.status(403).build();
            }
        }

        boolean isExpired = vaptReportService.isReportExpired(report);

        // Create detached report to ensure all fields are included
        VaptReport detachedReport = new VaptReport();
        detachedReport.setId(report.getId());
        detachedReport.setReportName(report.getReportName());
        detachedReport.setStatus(report.getStatus());
        detachedReport.setAssessmentDate(report.getAssessmentDate());
        detachedReport.setExpiryDate(report.getExpiryDate());
        detachedReport.setReportVersion(report.getReportVersion());
        detachedReport.setPreparedBy(report.getPreparedBy());
        detachedReport.setReviewedBy(report.getReviewedBy());
        detachedReport.setSubmittedTo(report.getSubmittedTo());
        detachedReport.setObjective(report.getObjective());
        detachedReport.setScope(report.getScope());
        detachedReport.setApproach(report.getApproach());
        detachedReport.setKeyHighlights(report.getKeyHighlights());
        detachedReport.setAssetType(report.getAssetType());
        detachedReport.setUrls(report.getUrls());
        detachedReport.setStartDate(report.getStartDate());
        detachedReport.setEndDate(report.getEndDate());
        detachedReport.setTesters(report.getTesters());
        detachedReport.setCriticalCount(report.getCriticalCount());
        detachedReport.setHighCount(report.getHighCount());
        detachedReport.setMediumCount(report.getMediumCount());
        detachedReport.setLowCount(report.getLowCount());
        detachedReport.setInfoCount(report.getInfoCount());
        detachedReport.setRecommendations(report.getRecommendations());
        detachedReport.setNextSteps(report.getNextSteps());
        detachedReport.setApprovedBy(report.getApprovedBy());
        detachedReport.setOverallRisk(report.getOverallRisk());
        detachedReport.setPostureLevel(report.getPostureLevel());
        detachedReport.setTotalDays(report.getTotalDays());
        detachedReport.setCreatedAt(report.getCreatedAt());
        detachedReport.setUpdatedAt(report.getUpdatedAt());

        // Detach client and application if they exist
        if (report.getClient() != null) {
            Client detachedClient = new Client();
            detachedClient.setId(report.getClient().getId());
            detachedClient.setClientName(report.getClient().getClientName());
            detachedClient.setEmail(report.getClient().getEmail());
            detachedClient.setContactNumber(report.getClient().getContactNumber());
            detachedClient.setCreatedAt(report.getClient().getCreatedAt());
            detachedClient.setUpdatedAt(report.getClient().getUpdatedAt());
            detachedReport.setClient(detachedClient);
        }

        if (report.getApplication() != null) {
            Application detachedApplication = new Application();
            detachedApplication.setId(report.getApplication().getId());
            detachedApplication.setApplicationName(report.getApplication().getApplicationName());
            detachedApplication.setEnvironment(report.getApplication().getEnvironment());
            detachedApplication.setTechnologyStack(report.getApplication().getTechnologyStack());
            detachedApplication.setCreatedAt(report.getApplication().getCreatedAt());
            detachedApplication.setUpdatedAt(report.getApplication().getUpdatedAt());
            detachedReport.setApplication(detachedApplication);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("report", detachedReport);
        response.put("isExpired", isExpired);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{reportId}/config")
    public ResponseEntity<Object> updateReportConfig(@PathVariable Long reportId, @RequestBody Map<String, Object> config) {
        try {
            // Check user permissions - only ADMIN can update report config
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Access denied. You do not have permission to update report configuration.");
                return ResponseEntity.status(403).body(errorResponse);
            }

            // Check if report is expired before allowing config updates
            if (vaptReportService.isReportExpired(reportId)) {
                throw new RuntimeException("Cannot update report configuration: Report has expired");
            }

            System.out.println("Updating report config for report ID: " + reportId);
            System.out.println("Config data: " + config);
            VaptReport updatedReport = vaptReportService.updateReportConfig(reportId, config);
            System.out.println("Report config updated successfully");
            return ResponseEntity.ok(updatedReport);
        } catch (Exception e) {
            System.err.println("Error updating report config: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }


    @PostMapping("/{reportId}/add-test-cases")
    public ResponseEntity<Map<String, Object>> addTestCasesToReport(@PathVariable Long reportId, @RequestBody Map<String, Object> request) {
        try {
            // Check user permissions - only ADMIN can add test cases
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Access denied. You do not have permission to add test cases.");
                return ResponseEntity.status(403).body(errorResponse);
            }

            // Check if report is expired before allowing additions
            if (vaptReportService.isReportExpired(reportId)) {
                throw new RuntimeException("Cannot add test cases: Report has expired");
            }

            @SuppressWarnings("unchecked")
            List<Number> rawTestPlanIds = (List<Number>) request.get("testPlanIds");
            List<Long> newTestPlanIds = rawTestPlanIds.stream()
                    .map(Number::longValue)
                    .collect(java.util.stream.Collectors.toList());

            System.out.println("Adding test cases to report ID: " + reportId + ", test plan IDs: " + newTestPlanIds);

            VaptReport report = vaptReportService.getVaptReportById(reportId)
                    .orElseThrow(() -> new RuntimeException("VAPT report not found"));

            // Get existing test cases to avoid duplicates
            List<VaptTestCase> existingTestCases = vaptReportService.getVaptTestCases(reportId);
            List<Long> existingTestPlanIds = existingTestCases.stream()
                    .map(tc -> tc.getTestPlan().getId())
                    .collect(java.util.stream.Collectors.toList());

            // Filter out test plans that are already added
            List<Long> testPlanIdsToAdd = newTestPlanIds.stream()
                    .filter(id -> !existingTestPlanIds.contains(id))
                    .collect(java.util.stream.Collectors.toList());

            if (testPlanIdsToAdd.isEmpty()) {
                Map<String, Object> response = new HashMap<>();
                response.put("message", "All selected test cases are already added to the report");
                response.put("addedCount", 0);
                return ResponseEntity.ok(response);
            }

            // Add new test cases
            List<TestPlan> testPlansToAdd = vaptReportService.getTestPlanRepository().findAllById(testPlanIdsToAdd);

            for (TestPlan testPlan : testPlansToAdd) {
                VaptTestCase vaptTestCase = new VaptTestCase();
                vaptTestCase.setVaptReport(report);
                vaptTestCase.setTestPlan(testPlan);
                vaptTestCase.setStatus(VaptTestCase.Status.NOT_STARTED);
                vaptTestCase.setDescription(testPlan.getDescription());
                vaptTestCase.setTestProcedure(testPlan.getTestProcedure());
                vaptTestCase.setVulnerabilityStatus(VaptTestCase.VulnerabilityStatus.OPEN);
                // Removed setUpdatedBy - no user tracking needed
                vaptReportService.getVaptTestCaseRepository().save(vaptTestCase);
                System.out.println("Added new test case with ID: " + vaptTestCase.getId());
            }

            // Force flush to ensure all test cases are committed
            vaptReportService.getVaptTestCaseRepository().flush();

            // Fetch updated test cases
            List<VaptTestCase> updatedTestCases = vaptReportService.getVaptTestCases(reportId);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Successfully added " + testPlansToAdd.size() + " test cases to the report");
            response.put("addedCount", testPlansToAdd.size());
            response.put("testCases", updatedTestCases);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error adding test cases to report: " + e.getMessage());
            e.printStackTrace();
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/{reportId}/modify")
    public ResponseEntity<Map<String, Object>> getReportForModification(@PathVariable Long reportId) {
        try {
            System.out.println("Getting report for modification: " + reportId);

            // Check permissions for MANAGER/DEVELOPER access
            User currentUser = authService.getCurrentUser();
            if (currentUser != null && currentUser.getRole() != User.Role.ADMIN) {
                if (!currentUser.getCanViewOnlyVaptReports()) {
                    Map<String, Object> errorResponse = new HashMap<>();
                    errorResponse.put("error", "Access denied. You do not have permission to view reports.");
                    return ResponseEntity.status(403).body(errorResponse);
                }
            }

            VaptReport report = vaptReportService.getVaptReportById(reportId)
                    .orElseThrow(() -> new RuntimeException("VAPT report not found"));

            List<VaptTestCase> testCases = vaptReportService.getVaptTestCases(reportId);

            // Get all available test plans for the client/application
            List<TestPlan> availableTestPlans = vaptReportService.getTestPlansForReport(reportId);

            Map<String, Object> response = new HashMap<>();
            response.put("report", report);
            response.put("testCases", testCases);
            response.put("availableTestPlans", availableTestPlans);
            response.put("selectedTestPlanIds", testCases.stream()
                    .map(tc -> tc.getTestPlan().getId())
                    .collect(java.util.stream.Collectors.toList()));

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error getting report for modification: " + e.getMessage());
            e.printStackTrace();
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @DeleteMapping("/{reportId}")
    public ResponseEntity<?> deleteVaptReportOld(@PathVariable Long reportId) {
        try {
            // Temporary fallback to old endpoint for testing
            vaptReportService.deleteVaptReport(reportId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PostMapping("/{reportId}/delete")
    public ResponseEntity<?> deleteVaptReport(@PathVariable Long reportId, @RequestBody Map<String, String> request) {
        try {
            // Check user permissions - only ADMIN can delete reports
            User currentUser = authService.getCurrentUser();
            if (currentUser == null || currentUser.getRole() != User.Role.ADMIN) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Access denied. You do not have permission to delete reports.");
                return ResponseEntity.status(403).body(errorResponse);
            }

            String adminPassword = request.get("adminPassword");
            if (adminPassword == null || adminPassword.trim().isEmpty()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Admin password is required");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Validate password
            boolean isValidPassword = adminPassword.equals(currentUser.getPasswordHash());
            if (!isValidPassword) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Invalid password");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            vaptReportService.deleteVaptReport(reportId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PostMapping("/{reportId}/signatures/{signatureType}")
    public ResponseEntity<Map<String, String>> uploadSignature(@PathVariable Long reportId, @PathVariable String signatureType, @RequestParam("file") MultipartFile file) throws IOException {
        try {
            // Validate signature type
            if (!signatureType.equals("preparedBy") && !signatureType.equals("reviewedBy") && !signatureType.equals("approvedBy")) {
                Map<String, String> errorMap = new HashMap<>();
                errorMap.put("error", "Invalid signature type. Must be preparedBy, reviewedBy, or approvedBy");
                return ResponseEntity.badRequest().body(errorMap);
            }

            // Validate file type - only images allowed for signatures
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                Map<String, String> errorMap = new HashMap<>();
                errorMap.put("error", "Only image files are allowed for signatures");
                return ResponseEntity.badRequest().body(errorMap);
            }

            // Validate file size (max 2MB)
            if (file.getSize() > 2 * 1024 * 1024) {
                Map<String, String> errorMap = new HashMap<>();
                errorMap.put("error", "Signature image must be less than 2MB");
                return ResponseEntity.badRequest().body(errorMap);
            }

            // Create signatures directory
            String signaturesDir = System.getProperty("user.dir") + "/uploads/signatures/";
            Path signaturesPath = Paths.get(signaturesDir);
            if (!Files.exists(signaturesPath)) {
                Files.createDirectories(signaturesPath);
            }

            // Generate unique filename
            String fileExtension = getFileExtension(file.getOriginalFilename());
            String fileName = "signature_" + reportId + "_" + signatureType + "_" + System.currentTimeMillis() + "." + fileExtension;
            Path filePath = signaturesPath.resolve(fileName);

            // Save file
            Files.copy(file.getInputStream(), filePath);

            // Store relative path in report config
            String relativePath = "/uploads/signatures/" + fileName;
            Map<String, Object> config = new HashMap<>();
            config.put(signatureType + "Signature", relativePath);
            vaptReportService.updateReportConfig(reportId, config);

            Map<String, String> successMap = new HashMap<>();
            successMap.put("message", "Signature uploaded successfully");
            successMap.put("signatureType", signatureType);
            successMap.put("filePath", relativePath);
            return ResponseEntity.ok(successMap);
        } catch (Exception e) {
            System.err.println("Error uploading signature: " + e.getMessage());
            e.printStackTrace();
            Map<String, String> errorMap = new HashMap<>();
            errorMap.put("error", "Failed to upload signature");
            return ResponseEntity.internalServerError().body(errorMap);
        }
    }

    @DeleteMapping("/{reportId}/signatures/{signatureType}")
    public ResponseEntity<Map<String, String>> deleteSignature(@PathVariable Long reportId, @PathVariable String signatureType) {
        try {
            // Validate signature type
            if (!signatureType.equals("preparedBy") && !signatureType.equals("reviewedBy") && !signatureType.equals("approvedBy")) {
                Map<String, String> errorMap = new HashMap<>();
                errorMap.put("error", "Invalid signature type");
                return ResponseEntity.badRequest().body(errorMap);
            }

            // Remove signature from report config
            Map<String, Object> config = new HashMap<>();
            config.put(signatureType + "Signature", null);
            vaptReportService.updateReportConfig(reportId, config);

            Map<String, String> successMap = new HashMap<>();
            successMap.put("message", "Signature deleted successfully");
            successMap.put("signatureType", signatureType);
            return ResponseEntity.ok(successMap);
        } catch (Exception e) {
            System.err.println("Error deleting signature: " + e.getMessage());
            e.printStackTrace();
            Map<String, String> errorMap = new HashMap<>();
            errorMap.put("error", "Failed to delete signature");
            return ResponseEntity.internalServerError().body(errorMap);
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || fileName.lastIndexOf('.') == -1) {
            return "png"; // default extension
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }

    @GetMapping("/user-reports")
    public ResponseEntity<List<Map<String, Object>>> getUserReports(
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) Long applicationId) {
        try {
            // Get current user for permission checks
            User currentUser = authService.getCurrentUser();

            List<VaptReport> reports;

            if (clientId != null && applicationId != null) {
                // Filter by both client and application
                reports = vaptReportService.getVaptReportRepository().findByClientIdAndApplicationId(clientId, applicationId);
            } else if (clientId != null) {
                // Filter by client only
                reports = vaptReportService.getVaptReportRepository().findByClientId(clientId);
            } else {
                // No filters - return all reports (backward compatibility)
                reports = vaptReportService.getVaptReportRepository().findAll();
            }

            // Apply permission-based filtering for non-admin users
            if (currentUser != null && currentUser.getRole() != User.Role.ADMIN) {
                // MANAGER and DEVELOPER roles need canViewOnlyVaptReports permission
                if (!currentUser.getCanViewOnlyVaptReports()) {
                    return ResponseEntity.status(403).build();
                }
                // Non-admin users can only see reports for applications they have access to
                List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                        .map(Application::getId)
                        .collect(java.util.stream.Collectors.toList());

                reports = reports.stream()
                        .filter(report -> accessibleApplicationIds.contains(report.getApplication().getId()))
                        .collect(java.util.stream.Collectors.toList());
            }

            List<Map<String, Object>> response = reports.stream().map(report -> {
                Map<String, Object> reportData = new HashMap<>();
                reportData.put("id", report.getId());
                reportData.put("reportName", report.getReportName());
                reportData.put("clientName", report.getClient() != null ? report.getClient().getClientName() : "Unknown");
                reportData.put("applicationName", report.getApplication() != null ? report.getApplication().getApplicationName() : "Unknown");
                reportData.put("status", report.getStatus().toString());
                reportData.put("createdAt", report.getCreatedAt());
                reportData.put("assessmentDate", report.getAssessmentDate());
                reportData.put("isExpired", vaptReportService.isReportExpired(report));
                reportData.put("criticalCount", report.getCriticalCount());
                reportData.put("highCount", report.getHighCount());
                reportData.put("mediumCount", report.getMediumCount());
                reportData.put("lowCount", report.getLowCount());
                reportData.put("infoCount", report.getInfoCount());
                return reportData;
            }).collect(java.util.stream.Collectors.toList());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error getting user reports: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/all-vulnerabilities")
    public ResponseEntity<List<Map<String, Object>>> getAllVulnerabilities() {
        try {
            System.out.println("Fetching all vulnerabilities (all test cases)...");

            // Check permissions for MANAGER/DEVELOPER access
            User currentUser = authService.getCurrentUser();
            if (currentUser != null && currentUser.getRole() != User.Role.ADMIN) {
                if (!currentUser.getCanViewOnlyVaptReports()) {
                    return ResponseEntity.ok(new java.util.ArrayList<>());
                }
            }

            // Get all VAPT reports and their test cases - return ALL test cases, not just failed ones
            List<VaptReport> reports = vaptReportService.getVaptReportRepository().findAll();
            List<VaptTestCase> allTestCases = new java.util.ArrayList<>();

            // Filter reports based on user access for non-admin users
            if (currentUser != null && currentUser.getRole() != User.Role.ADMIN) {
                List<Long> accessibleApplicationIds = currentUser.getAccessibleApplications().stream()
                        .map(Application::getId)
                        .collect(java.util.stream.Collectors.toList());

                reports = reports.stream()
                        .filter(report -> accessibleApplicationIds.contains(report.getApplication().getId()))
                        .collect(java.util.stream.Collectors.toList());
            }

            for (VaptReport report : reports) {
                List<VaptTestCase> testCases = vaptReportService.getVaptTestCases(report.getId());
                allTestCases.addAll(testCases);
            }

            System.out.println("Found " + allTestCases.size() + " test cases (vulnerabilities)");

            List<Map<String, Object>> vulnerabilities = allTestCases.stream().map(testCase -> {
                Map<String, Object> vulnData = new HashMap<>();
                vulnData.put("id", testCase.getId());
                vulnData.put("defectId", "VULN-" + testCase.getId()); // Generate defect ID
                vulnData.put("description", testCase.getFindings() != null ? testCase.getFindings() : testCase.getDescription());
                vulnData.put("severity", testCase.getTestPlan().getSeverity().toString());
                vulnData.put("status", testCase.getVulnerabilityStatus().toString());
                vulnData.put("client", testCase.getVaptReport().getClient());
                vulnData.put("application", testCase.getVaptReport().getApplication());
                vulnData.put("testPlan", testCase.getTestPlan());
                vulnData.put("createdAt", testCase.getCreatedAt());
                vulnData.put("updatedAt", testCase.getUpdatedAt());

                // Add new fields (will be null initially, can be updated later)
                vulnData.put("testedBy", null);
                vulnData.put("closedDate", testCase.getVulnerabilityStatus() == VaptTestCase.VulnerabilityStatus.CLOSED ? testCase.getUpdatedAt() : null);
                vulnData.put("manager", null);

                return vulnData;
            }).collect(java.util.stream.Collectors.toList());

            return ResponseEntity.ok(vulnerabilities);
        } catch (Exception e) {
            System.err.println("Error getting all vulnerabilities: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}
