
package com.defecttracker.service;

import com.defecttracker.entity.*;
import com.defecttracker.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.apache.poi.xwpf.usermodel.*;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.jfree.chart.ChartUtils;


import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.Base64;

@Service
public class VaptReportService {

    @Autowired
    private VaptReportRepository vaptReportRepository;

    public VaptReportRepository getVaptReportRepository() {
        return vaptReportRepository;
    }

    @Autowired
    private VaptTestCaseRepository vaptTestCaseRepository;

    @Autowired
    private VaptPocRepository vaptPocRepository;

    @Autowired
    private TestPlanRepository testPlanRepository;

    public VaptTestCaseRepository getVaptTestCaseRepository() {
        return vaptTestCaseRepository;
    }

    public TestPlanRepository getTestPlanRepository() {
        return testPlanRepository;
    }

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private ApplicationRepository applicationRepository;


    @Transactional
    public VaptReport getOrCreateVaptReport(Long clientId, Long applicationId, List<Long> selectedTestPlanIds, Object currentUser) {
        Optional<VaptReport> existingReport = vaptReportRepository.findByClientAndApplication(clientId, applicationId);

        if (existingReport.isPresent()) {
            return existingReport.get();
        }

        // Create new report
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new RuntimeException("Client not found"));
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new RuntimeException("Application not found"));

        VaptReport vaptReport = new VaptReport();
        vaptReport.setClient(client);
        vaptReport.setApplication(application);
        // Removed setCreatedBy - no user tracking
        vaptReport.setReportName("VAPT Report - " + client.getClientName() + " - " + application.getApplicationName());
        vaptReport.setStatus(VaptReport.Status.INITIALIZED);

        // Initialize new fields with default values
        vaptReport.setAssessmentDate(LocalDate.now());
        vaptReport.setExpiryDate(LocalDate.now().plusMonths(6));
        vaptReport.setReportVersion("1.0." + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")));
        vaptReport.setPreparedBy("Admin");
        vaptReport.setReviewedBy("Security Team Lead");
        vaptReport.setSubmittedTo(client.getClientName());
        vaptReport.setObjective("Comprehensive Vulnerability Assessment and Penetration Testing (VAPT) of " + application.getApplicationName() + ".");
        vaptReport.setScope(application.getApplicationName() + " (" + application.getEnvironment().toString() + ")");
        vaptReport.setApproach("Black Box Testing Methodology");
        vaptReport.setKeyHighlights("Automated report with charts and summaries");
        vaptReport.setOverallRisk("Minimal Risk");
        vaptReport.setAssetType("Web Application");
        vaptReport.setUrls(application.getApplicationName());
        vaptReport.setStartDate(LocalDate.now());
        vaptReport.setEndDate(LocalDate.now());
        vaptReport.setTotalDays(1L);
        vaptReport.setTesters("Admin");
        vaptReport.setCriticalCount(0L);
        vaptReport.setHighCount(0L);
        vaptReport.setMediumCount(0L);
        vaptReport.setLowCount(0L);
        vaptReport.setInfoCount(0L);
        vaptReport.setPostureLevel("Minimal Risk");
        vaptReport.setRecommendations("Implement proper input validation and sanitization. Regular security assessments and penetration testing. Keep all software and dependencies updated. Implement security headers and best practices. Conduct regular security awareness training.");
        vaptReport.setNextSteps("Remediate identified vulnerabilities. Conduct retesting. Monitor continuously.");
        vaptReport.setApprovedBy(client.getClientName());

        VaptReport savedReport = vaptReportRepository.save(vaptReport);

        // Create VaptTestCase entries only for selected test plans
        if (selectedTestPlanIds != null && !selectedTestPlanIds.isEmpty()) {
            List<TestPlan> selectedTestPlans = testPlanRepository.findAllById(selectedTestPlanIds);

            System.out.println("Found " + selectedTestPlans.size() + " test plans for IDs: " + selectedTestPlanIds);

            if (selectedTestPlans.isEmpty()) {
                throw new RuntimeException("No test plans found for the selected IDs: " + selectedTestPlanIds);
            }

            for (TestPlan testPlan : selectedTestPlans) {
                System.out.println("Creating test case for test plan: " + testPlan.getId() + " - " + testPlan.getVulnerabilityName());
                VaptTestCase vaptTestCase = new VaptTestCase();
                vaptTestCase.setVaptReport(savedReport);
                vaptTestCase.setTestPlan(testPlan);
                vaptTestCase.setStatus(VaptTestCase.Status.FAILED); // OPEN vulnerability status means FAILED status
                vaptTestCase.setDescription(testPlan.getDescription());
                vaptTestCase.setTestProcedure(testPlan.getTestProcedure());
                vaptTestCase.setVulnerabilityStatus(VaptTestCase.VulnerabilityStatus.OPEN);
                // Removed setUpdatedBy - no user tracking
                vaptTestCaseRepository.save(vaptTestCase);
                System.out.println("Created test case with ID: " + vaptTestCase.getId());
            }
        } else {
            System.out.println("No test plan IDs provided for report creation");
        }

        // Force flush to ensure all test cases are committed before returning
        vaptTestCaseRepository.flush();

        return savedReport;
    }

    public List<VaptTestCase> getVaptTestCases(Long vaptReportId) {
        return vaptTestCaseRepository.findByVaptReportIdOrdered(vaptReportId);
    }

    @Transactional
    public VaptTestCase updateVaptTestCase(Long testCaseId, VaptTestCase.Status status, String findings, String description, String testProcedure, TestPlan.Severity severity, VaptTestCase.VulnerabilityStatus vulnerabilityStatus, Object currentUser) {
        try {
            VaptTestCase vaptTestCase = vaptTestCaseRepository.findById(testCaseId)
                    .orElseThrow(() -> new RuntimeException("VAPT test case not found"));

            VaptTestCase.VulnerabilityStatus oldVulnerabilityStatus = vaptTestCase.getVulnerabilityStatus();

            vaptTestCase.setFindings(findings);
            // Use provided description and testProcedure if available, otherwise use from test plan
            if (description != null && !description.trim().isEmpty()) {
                vaptTestCase.setDescription(description);
            } else {
                vaptTestCase.setDescription(vaptTestCase.getTestPlan().getDescription());
            }
            if (testProcedure != null && !testProcedure.trim().isEmpty()) {
                vaptTestCase.setTestProcedure(testProcedure);
            } else {
                vaptTestCase.setTestProcedure(vaptTestCase.getTestPlan().getTestProcedure());
            }
            vaptTestCase.setSeverity(severity);
            vaptTestCase.setVulnerabilityStatus(vulnerabilityStatus);

            // Set closed date if status changed to CLOSED
            if (vulnerabilityStatus == VaptTestCase.VulnerabilityStatus.CLOSED && oldVulnerabilityStatus != VaptTestCase.VulnerabilityStatus.CLOSED) {
                vaptTestCase.setClosedDate(java.time.LocalDateTime.now());
            }

            // Set status based on vulnerability status - backend determines this, not frontend
            if (vulnerabilityStatus == VaptTestCase.VulnerabilityStatus.CLOSED) {
                vaptTestCase.setStatus(VaptTestCase.Status.PASSED);
            } else if (vulnerabilityStatus == VaptTestCase.VulnerabilityStatus.OPEN) {
                vaptTestCase.setStatus(VaptTestCase.Status.FAILED);
            } else {
                // Default fallback
                vaptTestCase.setStatus(VaptTestCase.Status.NOT_STARTED);
            }
            // Removed setUpdatedBy - no user tracking

            VaptTestCase savedTestCase = vaptTestCaseRepository.save(vaptTestCase);

            // Update report counts after test case update - ensure immediate consistency
            try {
                updateReportCounts(vaptTestCase.getVaptReport().getId());
            } catch (Exception countUpdateError) {
                System.err.println("Warning: Failed to update report counts after test case update: " + countUpdateError.getMessage());
                // Don't fail the entire operation if count update fails
            }

            return savedTestCase;
        } catch (Exception e) {
            System.err.println("Error updating VAPT test case " + testCaseId + ": " + e.getMessage());
            e.printStackTrace();
            throw e; // Re-throw to allow controller to handle
        }
    }

    @Transactional
    public VaptPoc addPoc(Long testCaseId, String fileName, String filePath, String description, String evidences, Object currentUser) {
        VaptTestCase vaptTestCase = vaptTestCaseRepository.findById(testCaseId)
                .orElseThrow(() -> new RuntimeException("VAPT test case not found"));

        VaptPoc poc = new VaptPoc();
        poc.setVaptTestCase(vaptTestCase);
        poc.setFileName(fileName);
        poc.setFilePath(filePath);
        poc.setDescription(description);
        poc.setEvidences(evidences);
        // Removed setUploadedBy - no user tracking

        return vaptPocRepository.save(poc);
    }

    public List<VaptPoc> getPocs(Long testCaseId) {
        return vaptPocRepository.findByVaptTestCaseId(testCaseId);
    }

    @Transactional
    public VaptPoc updatePoc(Long pocId, String description, Object currentUser) {
        VaptPoc poc = vaptPocRepository.findById(pocId)
                .orElseThrow(() -> new RuntimeException("PoC not found"));

        poc.setDescription(description);

        return vaptPocRepository.save(poc);
    }

    @Transactional
    public void deletePoc(Long pocId, Object currentUser) {
        VaptPoc poc = vaptPocRepository.findById(pocId)
                .orElseThrow(() -> new RuntimeException("PoC not found"));

        // Delete the physical file if it exists
        if (poc.getFilePath() != null) {
            try {
                java.nio.file.Path filePath = java.nio.file.Paths.get(poc.getFilePath());
                java.nio.file.Files.deleteIfExists(filePath);
            } catch (Exception e) {
                // Log error but don't fail the operation
                System.err.println("Failed to delete file: " + poc.getFilePath());
            }
        }

        vaptPocRepository.delete(poc);
    }

    @Transactional
    public void deleteTestCase(Long testCaseId, Object currentUser) {
        VaptTestCase testCase = vaptTestCaseRepository.findById(testCaseId)
                .orElseThrow(() -> new RuntimeException("VAPT test case not found"));

        // Delete all POCs associated with this test case
        List<VaptPoc> pocs = getPocs(testCaseId);
        for (VaptPoc poc : pocs) {
            deletePoc(poc.getId(), currentUser);
        }

        // Delete the test case
        vaptTestCaseRepository.delete(testCase);

        // Update report counts after deletion
        try {
            updateReportCounts(testCase.getVaptReport().getId());
        } catch (Exception countUpdateError) {
            System.err.println("Warning: Failed to update report counts after test case deletion: " + countUpdateError.getMessage());
            // Don't fail the entire operation if count update fails
        }
    }

    public Optional<VaptReport> getVaptReportById(Long id) {
        return vaptReportRepository.findById(id);
    }

    public String generateDocxReport(Long reportId) throws IOException {
        VaptReport report = getVaptReportById(reportId)
                .orElseThrow(() -> new RuntimeException("VAPT report not found"));
        List<VaptTestCase> testCases = getVaptTestCases(reportId);

        // Filter testCases to only OPEN vulnerabilities for summary counts
        List<VaptTestCase> openTestCases = testCases.stream()
                .filter(tc -> tc.getVulnerabilityStatus() == VaptTestCase.VulnerabilityStatus.OPEN)
                .collect(Collectors.toList());

        Map<String, Long> severityCounts = openTestCases.stream()
                .collect(Collectors.groupingBy(
                        tc -> tc.getTestPlan().getSeverity().toString(),
                        Collectors.counting()
                ));
        long totalVulnerabilities = severityCounts.values().stream().mapToLong(Long::longValue).sum();

        // Charts from HTML generator
        String riskDistributionChart = generateRiskDistributionChart(severityCounts);
        String vulnerableAssetsChart = generateVulnerableAssetsChart(testCases);
        String topApplicationsChart = generateTopApplicationsChart();

        // Reports directory (cross-platform)
        String reportsDir = System.getProperty("user.dir") + "/reports/";
        Path reportsPath = Paths.get(reportsDir);
        if (!Files.exists(reportsPath)) Files.createDirectories(reportsPath);
        String fileName = "vapt-report-" + reportId + ".docx";
        String filePath = reportsDir + fileName;

        try (XWPFDocument document = new XWPFDocument()) {
                // Cover Page - Matching HTML design with colors
                XWPFParagraph coverTitle = document.createParagraph();
                coverTitle.setAlignment(ParagraphAlignment.CENTER);
                XWPFRun coverRun = coverTitle.createRun();
                coverRun.setBold(true); coverRun.setFontSize(24);
                coverRun.setColor("00c6ff"); // Cyber blue
                coverRun.setText("DEFECTRIX");
                coverRun.addBreak();
                XWPFRun subtitleRun = coverTitle.createRun();
                subtitleRun.setFontSize(18);
                subtitleRun.setColor("0072ff");
                subtitleRun.setText("Cybersecurity Intelligence Platform");
                subtitleRun.addBreak();
                XWPFRun reportTitleRun = coverTitle.createRun();
                reportTitleRun.setBold(true); reportTitleRun.setFontSize(20);
                reportTitleRun.setColor("00ff8f"); // Cyber green
                reportTitleRun.setText("VAPT Assessment Report");
                reportTitleRun.addBreak();

                // Client and Application info with styling
                XWPFParagraph clientInfo = document.createParagraph();
                clientInfo.setAlignment(ParagraphAlignment.LEFT);
                clientInfo.setSpacingBefore(400);
                XWPFRun clientRun = clientInfo.createRun();
                clientRun.setText("Client: ");
                clientRun.setColor("c9d1d9"); // Light gray
                clientRun.setBold(true);
                XWPFRun clientValueRun = clientInfo.createRun();
                clientValueRun.setText(report.getClient().getClientName());
                clientValueRun.setColor("58a6ff"); // Blue
                clientValueRun.setFontFamily("Roboto Mono");
                clientRun.addBreak();
                clientRun.setText("Application: ");
                clientValueRun = clientInfo.createRun();
                clientValueRun.setText(report.getApplication().getApplicationName());
                clientValueRun.setColor("58a6ff");
                clientValueRun.setFontFamily("Roboto Mono");
                clientRun.addBreak();
                clientRun.setText("Date: ");
                clientValueRun = clientInfo.createRun();
                clientValueRun.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
                clientValueRun.setColor("58a6ff");
                clientValueRun.setFontFamily("Roboto Mono");
                clientRun.addBreak();

                // Document Attributes with table styling
                XWPFParagraph attrsTitle = document.createParagraph();
                attrsTitle.setSpacingBefore(400);
                XWPFRun at = attrsTitle.createRun(); at.setBold(true); at.setFontSize(16);
                at.setColor("00ff8f"); // Green
                at.setText("Document Attributes");
                XWPFTable attrs = document.createTable(3, 4);


                setRow(attrs.getRow(0), new String[]{"Date of Assessment", LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")), "Version", getVersion()});
                setRow(attrs.getRow(1), new String[]{"Prepared by", report.getPreparedBy() != null ? report.getPreparedBy() : "Admin", "Reviewed by", "Security Team Lead"});
                setRow(attrs.getRow(2), new String[]{"Submitted to", report.getClient().getClientName(), "", ""});

                // Executive Summary with colors
                XWPFParagraph exTitle = document.createParagraph();
                exTitle.setSpacingBefore(400);
                XWPFRun exR = exTitle.createRun(); exR.setBold(true); exR.setFontSize(16);
                exR.setColor("00c6ff"); // Blue
                exR.setText("Executive Summary");
                XWPFParagraph exBody = document.createParagraph();
                XWPFRun ex = exBody.createRun();
                ex.setText("Objective: ");
                ex.setBold(true);
                ex.setColor("c9d1d9");
                XWPFRun exValue = exBody.createRun();
                exValue.setText((report.getObjective() != null ? report.getObjective() : "Comprehensive VAPT assessment"));
                exValue.setColor("58a6ff");
                ex.addBreak();
                ex.setText("Scope: ");
                exValue = exBody.createRun();
                exValue.setText((report.getScope() != null ? report.getScope() : report.getApplication().getApplicationName() + " (" + report.getApplication().getEnvironment().toString() + ")"));
                exValue.setColor("58a6ff");
                ex.addBreak();
                ex.setText("Approach: ");
                exValue = exBody.createRun();
                exValue.setText((report.getApproach() != null ? report.getApproach() : "Black Box Testing Methodology"));
                exValue.setColor("58a6ff");
                ex.addBreak();
                ex.setText("Overall Risk Posture: ");
                exValue = exBody.createRun();
                exValue.setText(calculateOverallRisk(severityCounts));
                exValue.setBold(true);
                exValue.setColor("f85149"); // Red for risk
                ex.addBreak();

                // VAPT Test Graphs with styled titles
                XWPFParagraph graphsTitle = document.createParagraph();
                graphsTitle.setSpacingBefore(400);
                XWPFRun gtr = graphsTitle.createRun(); gtr.setBold(true); gtr.setFontSize(16);
                gtr.setColor("00ff8f"); // Green
                gtr.setText("VAPT Test Graphs");
                insertBase64Png(document, riskDistributionChart);
                insertBase64Png(document, vulnerableAssetsChart);
                insertBase64Png(document, topApplicationsChart);

                // Auditing Scope
                XWPFParagraph scopeTitle = document.createParagraph(); scopeTitle.setSpacingBefore(400);
                XWPFRun sc = scopeTitle.createRun(); sc.setBold(true); sc.setFontSize(16);
                sc.setColor("00c6ff");
                sc.setText("Auditing Scope");
                XWPFTable scope = document.createTable(4, 2);
                setRow(scope.getRow(0), new String[]{"Client Name", report.getClient().getClientName()});
                setRow(scope.getRow(1), new String[]{"Application Name", report.getApplication().getApplicationName()});
                setRow(scope.getRow(2), new String[]{"Asset Type", report.getAssetType() != null ? report.getAssetType() : "Web Application"});
                setRow(scope.getRow(3), new String[]{"Environment", report.getApplication().getEnvironment().toString()});

                // Project Timeframe
                XWPFParagraph tfTitle = document.createParagraph(); tfTitle.setSpacingBefore(400);
                XWPFRun tfr = tfTitle.createRun(); tfr.setBold(true); tfr.setFontSize(16);
                tfr.setColor("00c6ff");
                tfr.setText("Project Timeframe");
                XWPFTable tf = document.createTable(4, 2);
                setRow(tf.getRow(0), new String[]{"Start Date", report.getStartDate() != null ? report.getStartDate().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")) : (report.getCreatedAt() != null ? report.getCreatedAt().toLocalDate().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")) : "N/A")});
                setRow(tf.getRow(1), new String[]{"End Date", report.getEndDate() != null ? report.getEndDate().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")) : LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"))});
                setRow(tf.getRow(2), new String[]{"Total Days", String.valueOf(report.getTotalDays() != null ? report.getTotalDays() : calculateTestingDays(report.getCreatedAt()))});
                setRow(tf.getRow(3), new String[]{"Testers", report.getTesters() != null ? report.getTesters() : "Admin"});

                // Methodologies & Standards
                XWPFParagraph methTitle = document.createParagraph(); methTitle.setSpacingBefore(400);
                XWPFRun mr = methTitle.createRun(); mr.setBold(true); mr.setFontSize(16);
                mr.setColor("00ff8f");
                mr.setText("Methodologies & Standards");
                XWPFParagraph ml = document.createParagraph();
                XWPFRun mlr = ml.createRun();
                mlr.setColor("58a6ff");
                mlr.setText("• OWASP Testing Guide v4.2");
                mlr.addBreak();
                mlr.setText("• PTES");
                mlr.addBreak();
                mlr.setText("• OSSTMM");
                mlr.addBreak();
                mlr.setText("• WSTG");
                mlr.addBreak();
                mlr.setText("• NIST SP 800-115");
                mlr.addBreak();

                // Risk Ratings and Threat Level with colored severity badges
                XWPFParagraph rrTitle = document.createParagraph(); rrTitle.setSpacingBefore(400);
                XWPFRun rrr = rrTitle.createRun(); rrr.setBold(true); rrr.setFontSize(16);
                rrr.setColor("f85149"); // Red
                rrr.setText("Risk Ratings and Threat Level");
                XWPFTable rr = document.createTable(5, 2);
                setRow(rr.getRow(0), new String[]{"Critical", "Immediate, direct, and demonstrable impact to business, data, or systems. (e.g., RCE, Full Auth Bypass)"});
                setRow(rr.getRow(1), new String[]{"High", "Significant impact on confidentiality, integrity, or availability. (e.g., SQLi, Stored XSS, IDOR)"});
                setRow(rr.getRow(2), new String[]{"Medium", "Potential to impact business, but requires more complex exploitation. (e.g., Reflected XSS, CSRF)"});
                setRow(rr.getRow(3), new String[]{"Low", "Minor security weakness with low or limited impact. (e.g., Info Disclosure, Weak SSL Ciphers)"});
                setRow(rr.getRow(4), new String[]{"Info", "Observational finding or security best practice recommendation."});

                // Vulnerability Summary with colored counts
                XWPFParagraph vsTitle = document.createParagraph(); vsTitle.setSpacingBefore(400);
                XWPFRun vsr = vsTitle.createRun(); vsr.setBold(true); vsr.setFontSize(16);
                vsr.setColor("f08833"); // Orange
                vsr.setText("Vulnerability Summary");
                XWPFTable vs = document.createTable(6, 2);
                setRow(vs.getRow(0), new String[]{"Critical", String.valueOf(severityCounts.getOrDefault("CRITICAL", 0L))});
                setRow(vs.getRow(1), new String[]{"High", String.valueOf(severityCounts.getOrDefault("HIGH", 0L))});
                setRow(vs.getRow(2), new String[]{"Medium", String.valueOf(severityCounts.getOrDefault("MEDIUM", 0L))});
                setRow(vs.getRow(3), new String[]{"Low", String.valueOf(severityCounts.getOrDefault("LOW", 0L))});
                setRow(vs.getRow(4), new String[]{"Info", String.valueOf(severityCounts.getOrDefault("INFO", 0L))});
                setRow(vs.getRow(5), new String[]{"Total", String.valueOf(totalVulnerabilities)});
                insertBase64Png(document, riskDistributionChart);

                // Test Case Details table - Show ALL test cases (OPEN and CLOSED)
                XWPFParagraph tcTitle = document.createParagraph(); tcTitle.setSpacingBefore(400);
                XWPFRun tcr = tcTitle.createRun(); tcr.setBold(true); tcr.setFontSize(16);
                tcr.setColor("dbab09"); // Yellow
                tcr.setText("Test Case Details");
        
                XWPFTable tcTable = document.createTable(testCases.size() + 1, 8);
                // Set headers
                XWPFTableRow headerRow = tcTable.getRow(0);
                headerRow.getCell(0).setText("Test Case ID");
                headerRow.getCell(1).setText("Vulnerability Name");
                headerRow.getCell(2).setText("Severity");
                headerRow.getCell(3).setText("Status");
                headerRow.getCell(4).setText("Description");
                headerRow.getCell(5).setText("Test Procedure");
                headerRow.getCell(6).setText("Findings");
                headerRow.getCell(7).setText("Vulnerability Status");
        
                // Add data rows - Show ALL test cases
                for (int i = 0; i < testCases.size(); i++) {
                    VaptTestCase testCase = testCases.get(i);
                    XWPFTableRow row = tcTable.getRow(i + 1);
                    row.getCell(0).setText(testCase.getTestPlan().getTestCaseId());
                    row.getCell(1).setText(testCase.getTestPlan().getVulnerabilityName());
                    row.getCell(2).setText(testCase.getTestPlan().getSeverity().toString());
                    row.getCell(3).setText(getStatusDisplay(testCase.getStatus()));
                    row.getCell(4).setText(testCase.getTestPlan().getDescription());
                    row.getCell(5).setText(testCase.getTestPlan().getTestProcedure());
                    row.getCell(6).setText(testCase.getFindings() != null ? testCase.getFindings() : "N/A");
                    row.getCell(7).setText(testCase.getVulnerabilityStatus().toString());
                }

                // Detailed Observations with severity-based coloring - Show ALL test cases
                XWPFParagraph obTitle = document.createParagraph(); obTitle.setSpacingBefore(400);
                XWPFRun obr = obTitle.createRun(); obr.setBold(true); obr.setFontSize(16);
                obr.setColor("dbab09"); // Yellow
                obr.setText("Detailed Observations");
                for (VaptTestCase testCase : testCases) {
                    XWPFParagraph cTitle = document.createParagraph();
                    cTitle.setSpacingBefore(200);
                    XWPFRun crun = cTitle.createRun(); crun.setBold(true); crun.setFontSize(14);
                    // Color based on severity
                    String severityColor = getSeverityColor(testCase.getTestPlan().getSeverity().toString());
                    crun.setColor(severityColor);
                    String statusText = testCase.getStatus() != null ? " [" + testCase.getStatus().toString() + "]" : " [NOT_STARTED]";
                    crun.setText("Bug: " + testCase.getTestPlan().getVulnerabilityName() + " (" + testCase.getTestPlan().getSeverity() + ")" + statusText);

                    XWPFParagraph cBody = document.createParagraph();
                    XWPFRun cb = cBody.createRun();
                    cb.setText("Affected URL / Asset: ");
                    cb.setColor("c9d1d9");
                    XWPFRun cbValue = cBody.createRun();
                    cbValue.setText(report.getApplication().getApplicationName());
                    cbValue.setColor("58a6ff");
                    cbValue.setFontFamily("Roboto Mono");
                    cb.addBreak();
                    cb.setText("Description: ");
                    cbValue = cBody.createRun();
                    cbValue.setText(testCase.getTestPlan().getDescription());
                    cbValue.setColor("c9d1d9");
                    cb.addBreak();
                    cb.setText("Attack Procedure: ");
                    cbValue = cBody.createRun();
                    cbValue.setText(testCase.getTestPlan().getTestProcedure());
                    cbValue.setColor("c9d1d9");
                    cb.addBreak();
                    cb.setText("Impact: ");
                    cbValue = cBody.createRun();
                    cbValue.setText(generateImpactDescription(testCase.getTestPlan().getSeverity()));
                    cbValue.setColor("f85149");
                    cb.addBreak();

                    // PoC handling removed for HTML reports - handled separately above
                }

                // Tools Used with styled icons
                XWPFParagraph toolsTitle = document.createParagraph(); toolsTitle.setSpacingBefore(400);
                XWPFRun tlr = toolsTitle.createRun(); tlr.setBold(true); tlr.setFontSize(16);
                tlr.setColor("00c6ff");
                tlr.setText("Tools Used for the Assessment");
                XWPFParagraph tl = document.createParagraph(); XWPFRun tlrun = tl.createRun();
                tlrun.setColor("00ff8f");
                for (String tool : new String[]{"Burp Suite", "Nmap", "Nessus", "OWASP ZAP", "Amass/Subfinder", "Dirsearch/Gobuster", "Custom Scripts"}) {
                    tlrun.setText("• " + tool); tlrun.addBreak();
                }
                XWPFParagraph tln = document.createParagraph(); tln.createRun().setText("All tools used in combination with manual verification and exploitation techniques.");

                // Conclusion & Recommendations with styled sections
                XWPFParagraph conTitle = document.createParagraph(); conTitle.setSpacingBefore(400);
                XWPFRun conr = conTitle.createRun(); conr.setBold(true); conr.setFontSize(16);
                conr.setColor("00ff8f");
                conr.setText("Conclusion & Recommendations");
                XWPFParagraph con = document.createParagraph(); XWPFRun conb = con.createRun();
                conb.setText("Overall application security posture: ");
                conb.setColor("c9d1d9");
                XWPFRun conValue = con.createRun();
                conValue.setText(calculateOverallRisk(severityCounts));
                conValue.setBold(true);
                conValue.setColor("f85149");
                conb.addBreak();
                conb.setText("Key Recommendations:");
                conb.setColor("00c6ff");
                conb.setBold(true);
                conb.addBreak();
                String[] recommendations = {
                    "Implement proper input validation and sanitization",
                    "Regular security assessments and penetration testing",
                    "Keep all software and dependencies updated",
                    "Implement security headers and best practices",
                    "Conduct regular security awareness training"
                };
                for (String rec : recommendations) {
                    conb.setText("• ");
                    conValue = con.createRun();
                    conValue.setText(rec);
                    conValue.setColor("58a6ff");
                    conb.addBreak();
                }
                conb.setText("Next Steps: ");
                conValue = con.createRun();
                conValue.setText((report.getNextSteps() != null ? report.getNextSteps() : "Remediate, Retest, Monitor continuously."));
                conValue.setColor("00ff8f");
                conb.addBreak();

                // Signatures with styled boxes
                XWPFParagraph sig = document.createParagraph(); sig.setSpacingBefore(400);
                XWPFRun s = sig.createRun();
                s.setText("Prepared by: ");
                s.setColor("c9d1d9");
                XWPFRun sValue = sig.createRun();
                sValue.setText((report.getPreparedBy() != null ? report.getPreparedBy() : "Admin"));
                sValue.setColor("58a6ff");
                sValue.setFontFamily("Roboto Mono");
                s.addBreak();
                s.setText("Reviewed by: ");
                sValue = sig.createRun();
                sValue.setText((report.getReviewedBy() != null ? report.getReviewedBy() : "Security Team Lead"));
                sValue.setColor("58a6ff");
                sValue.setFontFamily("Roboto Mono");
                s.addBreak();
                s.setText("Approved by: ");
                sValue = sig.createRun();
                sValue.setText((report.getApprovedBy() != null ? report.getApprovedBy() : report.getClient().getClientName()));
                sValue.setColor("58a6ff");
                sValue.setFontFamily("Roboto Mono");
                s.addBreak();

                // Footer with gradient styling
                XWPFParagraph foot = document.createParagraph();
                foot.setSpacingBefore(200);
                XWPFRun fr = foot.createRun();
                fr.setText("Generated automatically by DEFECTRIX | Confidential Report | © Root Lock Defense 2025");
                fr.setColor("8b949e");
                fr.setFontSize(10);

                try (FileOutputStream out = new FileOutputStream(filePath)) {
                    document.write(out);
                }
                return "/downloads/" + fileName;
            }
        catch (Exception e) {
            throw new IOException("Failed to generate styled DOCX report: " + e.getMessage(), e);
        }
    }

    private String getSeverityColor(String severity) {
        switch (severity.toUpperCase()) {
            case "CRITICAL": return "da3633"; // Red
            case "HIGH": return "f08833"; // Orange
            case "MEDIUM": return "dbab09"; // Yellow
            case "LOW": return "2f81f7"; // Blue
            case "INFO": return "6e7681"; // Gray
            default: return "c9d1d9"; // Light gray
        }
    }

    private void setRow(XWPFTableRow row, String[] values) {
        for (int i = 0; i < values.length; i++) {
            row.getCell(i).setText(values[i]);
        }
    }

    private void insertBase64Png(XWPFDocument document, String dataUrl) throws IOException {
        if (dataUrl == null || !dataUrl.startsWith("data:image/png;base64,")) return;
        String base64 = dataUrl.substring("data:image/png;base64,".length());
        byte[] bytes = Base64.getDecoder().decode(base64);
        XWPFParagraph p = document.createParagraph();
        XWPFRun run = p.createRun();
        try (InputStream is = new ByteArrayInputStream(bytes)) {
            run.addPicture(is, XWPFDocument.PICTURE_TYPE_PNG, "chart.png", org.apache.poi.util.Units.toEMU(400), org.apache.poi.util.Units.toEMU(250));
        } catch (org.apache.poi.openxml4j.exceptions.InvalidFormatException e) {
            throw new IOException(e);
        }
    }

    public String generateHtmlReport(Long reportId) throws IOException {
        VaptReport report = getVaptReportById(reportId)
                .orElseThrow(() -> new RuntimeException("VAPT report not found"));
        List<VaptTestCase> testCases = getVaptTestCases(reportId);

        // Filter testCases to only OPEN vulnerabilities for summary counts
        List<VaptTestCase> openTestCases = testCases.stream()
                .filter(tc -> tc.getVulnerabilityStatus() == VaptTestCase.VulnerabilityStatus.OPEN)
                .collect(Collectors.toList());

        Map<String, Long> severityCounts = openTestCases.stream()
                .collect(Collectors.groupingBy(
                        tc -> tc.getSeverity() != null ? tc.getSeverity().toString() : tc.getTestPlan().getSeverity().toString(),
                        Collectors.counting()
                ));

        // Create reports directory if it doesn't exist (cross-platform)
        String reportsDir = System.getProperty("user.dir") + "/reports/";
        Path reportsPath = Paths.get(reportsDir);
        if (!Files.exists(reportsPath)) {
            Files.createDirectories(reportsPath);
        }

        String fileName = "vapt-report-" + reportId + ".html";
        String filePath = reportsDir + fileName;

        // Get the HTML template
        String htmlTemplate = getHtmlTemplate();

        // Replace placeholders with dynamic data
        String htmlContent = populateHtmlTemplate(htmlTemplate, report, testCases, severityCounts);

        // Write to file
        try (FileWriter writer = new FileWriter(filePath)) {
            writer.write(htmlContent);
        }

        return "/downloads/" + fileName;
    }

    private String getHtmlTemplate() {
        return "<!DOCTYPE html>\n" +
                "<html lang=\"en\">\n" +
                "<head>\n" +
                "    <meta charset=\"UTF-8\">\n" +
                "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
                "    <title>Cybersecurity VAPT Report - Defectrix</title>\n" +
                "    <!-- External dependencies removed for offline compatibility -->\n" +
                "    <style>\n" +
                "        :root {\n" +
                "            --color-white: #FFFFFF;\n" +
                "            --color-dark-gray: #1F2937;\n" +
                "            --color-blue: #3B82F6;\n" +
                "            --color-light-gray: #F3F4F6;\n" +
                "            --color-border: #E5E7EB;\n" +
                "        }\n" +
                "        /* Base styles */\n" +
                "        * { box-sizing: border-box; }\n" +
                "        body { margin: 0; font-family: 'Trebuchet MS', 'Verdana', sans-serif, 'Segoe UI Emoji', 'Segoe UI Symbol', 'Apple Color Emoji', 'Android Emoji'; }\n" +
                "        .report-bg {\n" +
                "            background-color: var(--color-white);\n" +
                "            font-family: 'Trebuchet MS', 'Verdana', sans-serif;\n" +
                "            color: var(--color-dark-gray);\n" +
                "        }\n" +
                "        /* Layout utilities */\n" +
                "        .fixed { position: fixed; }\n" +
                "        .top-0 { top: 0; }\n" +
                "        .left-0 { left: 0; }\n" +
                "        .w-full { width: 100%; }\n" +
                "        .h-1 { height: 0.25rem; }\n" +
                "        .min-h-screen { min-height: 100vh; }\n" +
                "        .max-w-4xl { max-width: 56rem; }\n" +
                "        .mx-auto { margin-left: auto; margin-right: auto; }\n" +
                "        .p-4 { padding: 1rem; }\n" +
                "        .sm\\:p-12 { padding: 3rem; }\n" +
                "        .sm\\:p-16 { padding: 4rem; }\n" +
                "        .sm\\:p-24 { padding: 6rem; }\n" +
                "        .sm\\:p-32 { padding: 8rem; }\n" +
                "        .pb-16 { padding-bottom: 4rem; }\n" +
                "        .sm\\:pb-32 { padding-bottom: 8rem; }\n" +
                "        .pt-16 { padding-top: 4rem; }\n" +
                "        .border-t { border-top-width: 1px; }\n" +
                "        .border-b { border-bottom-width: 1px; }\n" +
                "        .border-l-4 { border-left-width: 4px; }\n" +
                "        .border-t-4 { border-top-width: 4px; }\n" +
                "        .border-gray-300 { border-color: #d1d5db; }\n" +
                "        .border-gray-300\\/50 { border-color: rgba(209, 213, 219, 0.5); }\n" +
                "        .border-blue-border { border-color: var(--color-blue); }\n" +
                "        .border-blue-accent { border-color: var(--color-blue); }\n" +
                "        .shadow-inner { box-shadow: inset 0 2px 4px 0 rgba(0, 0, 0, 0.06); }\n" +
                "        .shadow-lg { box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05); }\n" +
                "        .shadow-xl { box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04); }\n" +
                "        .shadow-2xl { box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25); }\n" +
                "        .shadow-blue-500\\/50 { box-shadow: 0 0 0 0 rgba(59, 130, 246, 0.5); }\n" +
                "        .shadow-blue-500\\/10 { box-shadow: 0 0 0 0 rgba(59, 130, 246, 0.1); }\n" +
                "        .shadow-orange-500\\/30 { box-shadow: 0 0 0 0 rgba(249, 115, 22, 0.3); }\n" +
                "        .shadow-orange-500\\/50 { box-shadow: 0 0 0 0 rgba(249, 115, 22, 0.5); }\n" +
                "        /* Background colors */\n" +
                "        .bg-blue-accent { background-color: var(--color-blue); }\n" +
                "        .bg-gray-50 { background-color: #f9fafb; }\n" +
                "        .bg-gray-100 { background-color: #f3f4f6; }\n" +
                "        .bg-gray-300 { background-color: #d1d5db; }\n" +
                "        .bg-gray-700 { background-color: #374151; }\n" +
                "        .bg-white { background-color: #ffffff; }\n" +
                "        .bg-red-50 { background-color: #fef2f2; }\n" +
                "        .bg-red-100 { background-color: #fee2e2; }\n" +
                "        .bg-green-100 { background-color: #dcfce7; }\n" +
                "        .blue-bg-light { background-color: rgba(59, 130, 246, 0.1); }\n" +
                "        /* Text colors */\n" +
                "        .text-white { color: #ffffff; }\n" +
                "        .text-gray-400 { color: #9ca3af; }\n" +
                "        .text-gray-500 { color: #6b7280; }\n" +
                "        .text-gray-600 { color: #4b5563; }\n" +
                "        .text-gray-700 { color: #374151; }\n" +
                "        .text-gray-800 { color: #1f2937; }\n" +
                "        .text-blue-800 { color: #1e40af; }\n" +
                "        .text-blue-accent { color: var(--color-blue); }\n" +
                "        .blue-accent { color: var(--color-blue); }\n" +
                "        .text-green-600 { color: #059669; }\n" +
                "        .text-green-700 { color: #047857; }\n" +
                "        .text-red-600 { color: #dc2626; }\n" +
                "        .text-red-700 { color: #b91c1c; }\n" +
                "        .text-yellow-600 { color: #d97706; }\n" +
                "        /* Font weights */\n" +
                "        .font-black { font-weight: 900; }\n" +
                "        .font-bold { font-weight: 700; }\n" +
                "        .font-semibold { font-weight: 600; }\n" +
                "        .font-medium { font-weight: 500; }\n" +
                "        .font-normal { font-weight: 400; }\n" +
                "        .font-light { font-weight: 300; }\n" +
                "        /* Font sizes */\n" +
                "        .text-xs { font-size: 0.75rem; line-height: 1rem; }\n" +
                "        .text-sm { font-size: 0.875rem; line-height: 1.25rem; }\n" +
                "        .text-base { font-size: 1rem; line-height: 1.5rem; }\n" +
                "        .text-lg { font-size: 1.125rem; line-height: 1.75rem; }\n" +
                "        .text-xl { font-size: 1.25rem; line-height: 1.75rem; }\n" +
                "        .text-2xl { font-size: 1.5rem; line-height: 2rem; }\n" +
                "        .text-3xl { font-size: 1.875rem; line-height: 2.25rem; }\n" +
                "        .text-5xl { font-size: 3rem; line-height: 1; }\n" +
                "        .sm\\:text-3xl { font-size: 1.875rem; line-height: 2.25rem; }\n" +
                "        .sm\\:text-4xl { font-size: 2.25rem; line-height: 2.5rem; }\n" +
                "        .sm\\:text-7xl { font-size: 4.5rem; line-height: 1; }\n" +
                "        .lg\\:text-8xl { font-size: 6rem; line-height: 1; }\n" +
                "        /* Spacing */\n" +
                "        .space-y-4 > * + * { margin-top: 1rem; }\n" +
                "        .space-y-6 > * + * { margin-top: 1.5rem; }\n" +
                "        .space-y-8 > * + * { margin-top: 2rem; }\n" +
                "        .space-y-10 > * + * { margin-top: 2.5rem; }\n" +
                "        .space-y-12 > * + * { margin-top: 3rem; }\n" +
                "        .space-y-16 > * + * { margin-top: 4rem; }\n" +
                "        .gap-4 { gap: 1rem; }\n" +
                "        .gap-6 { gap: 1.5rem; }\n" +
                "        .gap-8 { gap: 2rem; }\n" +
                "        .gap-10 { gap: 2.5rem; }\n" +
                "        .sm\\:gap-10 { gap: 2.5rem; }\n" +
                "        .sm\\:gap-6 { gap: 1.5rem; }\n" +
                "        .sm\\:gap-8 { gap: 2rem; }\n" +
                "        .sm\\:gap-10 { gap: 2.5rem; }\n" +
                "        .lg\\:gap-10 { gap: 2.5rem; }\n" +
                "        /* Flexbox */\n" +
                "        .flex { display: flex; }\n" +
                "        .inline-flex { display: inline-flex; }\n" +
                "        .flex-col { flex-direction: column; }\n" +
                "        .sm\\:flex-row { flex-direction: row; }\n" +
                "        .items-center { align-items: center; }\n" +
                "        .items-start { align-items: flex-start; }\n" +
                "        .justify-between { justify-content: space-between; }\n" +
                "        .justify-center { justify-content: center; }\n" +
                "        .justify-end { justify-content: flex-end; }\n" +
                "        .flex-wrap { flex-wrap: wrap; }\n" +
                "        /* Grid */\n" +
                "        .grid { display: grid; }\n" +
                "        .grid-cols-1 { grid-template-columns: repeat(1, minmax(0, 1fr)); }\n" +
                "        .grid-cols-2 { grid-template-columns: repeat(2, minmax(0, 1fr)); }\n" +
                "        .md\\:grid-cols-2 { grid-template-columns: repeat(2, minmax(0, 1fr)); }\n" +
                "        .md\\:grid-cols-3 { grid-template-columns: repeat(3, minmax(0, 1fr)); }\n" +
                "        .md\\:grid-cols-5 { grid-template-columns: repeat(5, minmax(0, 1fr)); }\n" +
                "        .lg\\:grid-cols-2 { grid-template-columns: repeat(2, minmax(0, 1fr)); }\n" +
                "        .lg\\:grid-cols-3 { grid-template-columns: repeat(3, minmax(0, 1fr)); }\n" +
                "        .lg\\:grid-cols-5 { grid-template-columns: repeat(5, minmax(0, 1fr)); }\n" +
                "        .lg\\:grid-cols-6 { grid-template-columns: repeat(6, minmax(0, 1fr)); }\n" +
                "        .sm\\:grid-cols-3 { grid-template-columns: repeat(3, minmax(0, 1fr)); }\n" +
                "        .sm\\:grid-cols-6 { grid-template-columns: repeat(6, minmax(0, 1fr)); }\n" +
                "        /* Positioning */\n" +
                "        .order-1 { order: 1; }\n" +
                "        .order-2 { order: 2; }\n" +
                "        .order-3 { order: 3; }\n" +
                "        .lg\\:order-2 { order: 2; }\n" +
                "        .lg\\:order-3 { order: 3; }\n" +
                "        /* Borders */\n" +
                "        .border { border-width: 1px; }\n" +
                "        .border-2 { border-width: 2px; }\n" +
                "        .border-t { border-top-width: 1px; }\n" +
                "        .border-b { border-bottom-width: 1px; }\n" +
                "        .border-l-4 { border-left-width: 4px; }\n" +
                "        .border-l-8 { border-left-width: 8px; }\n" +
                "        .border-t-4 { border-top-width: 4px; }\n" +
                "        .border-t-8 { border-top-width: 8px; }\n" +
                "        .border-b-2 { border-bottom-width: 2px; }\n" +
                "        .border-gray-300 { border-color: #d1d5db; }\n" +
                "        .border-gray-300\\/50 { border-color: rgba(209, 213, 219, 0.5); }\n" +
                "        .border-gray-400 { border-color: #9ca3af; }\n" +
                "        .border-gray-200 { border-color: #e5e7eb; }\n" +
                "        .border-red-300 { border-color: #fca5a5; }\n" +
                "        .border-red-500 { border-color: #ef4444; }\n" +
                "        .border-green-500 { border-color: #10b981; }\n" +
                "        .border-blue-border { border-color: var(--color-blue); }\n" +
                "        .border-blue-accent { border-color: var(--color-blue); }\n" +
                "        .border-orange-500 { border-color: #f97316; }\n" +
                "        .divide-x > * + * { border-left-width: 1px; border-color: #d1d5db; }\n" +
                "        .divide-gray-300 > * + * { border-color: #d1d5db; }\n" +
                "        .rounded { border-radius: 0.25rem; }\n" +
                "        .rounded-md { border-radius: 0.375rem; }\n" +
                "        .rounded-lg { border-radius: 0.5rem; }\n" +
                "        .rounded-xl { border-radius: 0.75rem; }\n" +
                "        .rounded-full { border-radius: 9999px; }\n" +
                "        .rounded-t-md { border-top-left-radius: 0.375rem; border-top-right-radius: 0.375rem; }\n" +
                "        .rounded-l-md { border-bottom-left-radius: 0.375rem; border-top-left-radius: 0.375rem; }\n" +
                "        .rounded-r-md { border-bottom-right-radius: 0.375rem; border-top-right-radius: 0.375rem; }\n" +
                "        /* Widths */\n" +
                "        .w-full { width: 100%; }\n" +
                "        .w-1\\/4 { width: 25%; }\n" +
                "        .w-3\\/4 { width: 75%; }\n" +
                "        .w-1\\/5 { width: 20%; }\n" +
                "        .w-4\\/5 { width: 80%; }\n" +
                "        .w-20 { width: 5rem; }\n" +
                "        .md\\:w-1\\/4 { width: 25%; }\n" +
                "        .md\\:w-3\\/4 { width: 75%; }\n" +
                "        /* Heights */\n" +
                "        .h-4 { height: 1rem; }\n" +
                "        .h-8 { height: 2rem; }\n" +
                "        .h-20 { height: 5rem; }\n" +
                "        .h-full { height: 100%; }\n" +
                "        /* Margins */\n" +
                "        .m-0 { margin: 0; }\n" +
                "        .mt-8 { margin-top: 2rem; }\n" +
                "        .mt-10 { margin-top: 2.5rem; }\n" +
                "        .mt-12 { margin-top: 3rem; }\n" +
                "        .mb-4 { margin-bottom: 1rem; }\n" +
                "        .mb-6 { margin-bottom: 1.5rem; }\n" +
                "        .mb-8 { margin-bottom: 2rem; }\n" +
                "        .mb-16 { margin-bottom: 4rem; }\n" +
                "        .sm\\:mb-16 { margin-bottom: 4rem; }\n" +
                "        .sm\\:mb-24 { margin-bottom: 6rem; }\n" +
                "        .sm\\:mt-8 { margin-top: 2rem; }\n" +
                "        .sm\\:mt-12 { margin-top: 3rem; }\n" +
                "        .sm\\:mt-16 { margin-top: 4rem; }\n" +
                "        .sm\\:mt-8 { margin-top: 2rem; }\n" +
                "        /* Padding */\n" +
                "        .p-2 { padding: 0.5rem; }\n" +
                "        .p-3 { padding: 0.75rem; }\n" +
                "        .p-4 { padding: 1rem; }\n" +
                "        .p-6 { padding: 1.5rem; }\n" +
                "        .p-8 { padding: 2rem; }\n" +
                "        .p-10 { padding: 2.5rem; }\n" +
                "        .sm\\:p-6 { padding: 1.5rem; }\n" +
                "        .sm\\:p-8 { padding: 2rem; }\n" +
                "        .sm\\:p-10 { padding: 2.5rem; }\n" +
                "        .px-2 { padding-left: 0.5rem; padding-right: 0.5rem; }\n" +
                "        .px-4 { padding-left: 1rem; padding-right: 1rem; }\n" +
                "        .px-5 { padding-left: 1.25rem; padding-right: 1.25rem; }\n" +
                "        .px-6 { padding-left: 1.5rem; padding-right: 1.5rem; }\n" +
                "        .px-8 { padding-left: 2rem; padding-right: 2rem; }\n" +
                "        .py-1 { padding-top: 0.25rem; padding-bottom: 0.25rem; }\n" +
                "        .py-2 { padding-top: 0.5rem; padding-bottom: 0.5rem; }\n" +
                "        .py-3 { padding-top: 0.75rem; padding-bottom: 0.75rem; }\n" +
                "        .py-4 { padding-top: 1rem; padding-bottom: 1rem; }\n" +
                "        .pb-2 { padding-bottom: 0.5rem; }\n" +
                "        .pb-4 { padding-bottom: 1rem; }\n" +
                "        .pt-6 { padding-top: 1.5rem; }\n" +
                "        .pt-8 { padding-top: 2rem; }\n" +
                "        .pl-4 { padding-left: 1rem; }\n" +
                "        /* Text alignment */\n" +
                "        .text-center { text-align: center; }\n" +
                "        .text-left { text-align: left; }\n" +
                "        .text-right { text-align: right; }\n" +
                "        .sm\\:text-right { text-align: right; }\n" +
                "        /* Text transformation */\n" +
                "        .uppercase { text-transform: uppercase; }\n" +
                "        .tracking-wider { letter-spacing: 0.05em; }\n" +
                "        .tracking-widest { letter-spacing: 0.1em; }\n" +
                "        .tracking-\\[0\\.3em\\] { letter-spacing: 0.3em; }\n" +
                "        .tracking-\\[0\\.4em\\] { letter-spacing: 0.4em; }\n" +
                "        .tracking-tight { letter-spacing: -0.025em; }\n" +
                "        /* Lists */\n" +
                "        .list-disc { list-style-type: disc; }\n" +
                "        .list-inside { list-style-position: inside; }\n" +
                "        .list-none { list-style-type: none; }\n" +
                "        /* Overflow */\n" +
                "        .overflow-hidden { overflow: hidden; }\n" +
                "        .overflow-y-auto { overflow-y: auto; }\n" +
                "        /* Object fit */\n" +
                "        .object-contain { object-fit: contain; }\n" +
                "        /* Max width/height */\n" +
                "        .max-w-full { max-width: 100%; }\n" +
                "        .max-h-16 { max-height: 4rem; }\n" +
                "        .max-w-40 { max-width: 10rem; }\n" +
                "        .h-auto { height: auto; }\n" +
                "        /* Tables */\n" +
                "        .border-collapse { border-collapse: collapse; }\n" +
                "        .table { display: table; }\n" +
                "        .thead { display: table-header-group; }\n" +
                "        .tbody { display: table-row-group; }\n" +
                "        .tr { display: table-row; }\n" +
                "        .th { display: table-cell; font-weight: 600; text-align: left; }\n" +
                "        .td { display: table-cell; }\n" +
                "        .text-left { text-align: left; }\n" +
                "        .text-center { text-align: center; }\n" +
                "        /* Visibility */\n" +
                "        .hidden { display: none; }\n" +
                "        .block { display: block; }\n" +
                "        /* Responsive visibility */\n" +
                "        @media (min-width: 640px) {\n" +
                "            .sm\\:block { display: block; }\n" +
                "            .sm\\:text-right { text-align: right; }\n" +
                "        }\n" +
                "        @media (min-width: 1024px) {\n" +
                "            .lg\\:block { display: block; }\n" +
                "        }\n" +
                "        /* Transitions */\n" +
                "        .transition { transition-property: color, background-color, border-color, text-decoration-color, fill, stroke, opacity, box-shadow, transform, filter, backdrop-filter; transition-timing-function: cubic-bezier(0.4, 0, 0.2, 1); transition-duration: 150ms; }\n" +
                "        .duration-150 { transition-duration: 150ms; }\n" +
                "        .duration-300 { transition-duration: 300ms; }\n" +
                "        /* Hover effects */\n" +
                "        .hover\\:bg-gray-100:hover { background-color: #f3f4f6; }\n" +
                "        .hover\\:shadow-blue-500\\/30:hover { box-shadow: 0 0 0 0 rgba(59, 130, 246, 0.3); }\n" +
                "        /* Page breaks */\n" +
                "        .page-break-after { page-break-after: always; }\n" +
                "        .page-break-before { page-break-before: always; }\n" +
                "        /* Severity classes */\n" +
                "        .severity-critical {\n" +
                "            background: linear-gradient(135deg, #EF4444 0%, #DC2626 100%);\n" +
                "            color: var(--color-white);\n" +
                "            font-weight: 900;\n" +
                "            box-shadow: 0 4px 15px rgba(239, 68, 68, 0.3);\n" +
                "            border: 2px solid #EF4444;\n" +
                "            text-shadow: 0 1px 2px rgba(0,0,0,0.5);\n" +
                "        }\n" +
                "        .severity-high {\n" +
                "            background: linear-gradient(135deg, #F97316 0%, #EA580C 100%);\n" +
                "            color: var(--color-white);\n" +
                "            font-weight: 900;\n" +
                "            box-shadow: 0 4px 15px rgba(249, 115, 22, 0.3);\n" +
                "            border: 2px solid #F97316;\n" +
                "            text-shadow: 0 1px 2px rgba(0,0,0,0.5);\n" +
                "        }\n" +
                "        .severity-medium {\n" +
                "            background: linear-gradient(135deg, #FACC15 0%, #EAB308 100%);\n" +
                "            color: var(--color-dark-gray);\n" +
                "            font-weight: 900;\n" +
                "            box-shadow: 0 4px 15px rgba(250, 204, 21, 0.3);\n" +
                "            border: 2px solid #FACC15;\n" +
                "            text-shadow: 0 1px 2px rgba(0,0,0,0.3);\n" +
                "        }\n" +
                "        .severity-low {\n" +
                "            background: linear-gradient(135deg, #A1A1AA 0%, #71717A 100%);\n" +
                "            color: var(--color-white);\n" +
                "            font-weight: 900;\n" +
                "            box-shadow: 0 4px 15px rgba(161, 161, 170, 0.3);\n" +
                "            border: 2px solid #A1A1AA;\n" +
                "            text-shadow: 0 1px 2px rgba(0,0,0,0.5);\n" +
                "        }\n" +
                "        .severity-info {\n" +
                "            background: linear-gradient(135deg, #10B981 0%, #059669 100%);\n" +
                "            color: var(--color-white);\n" +
                "            font-weight: 900;\n" +
                "            box-shadow: 0 4px 15px rgba(16, 185, 129, 0.3);\n" +
                "            border: 2px solid #10B981;\n" +
                "            text-shadow: 0 1px 2px rgba(0,0,0,0.5);\n" +
                "        }\n" +
                "        /* Section header */\n" +
                "        .section-header {\n" +
                "            border-bottom: 3px solid var(--color-blue);\n" +
                "            padding-bottom: 0.5rem;\n" +
                "            color: var(--color-dark-gray);\n" +
                "            font-weight: 900;\n" +
                "            font-size: 1.5rem;\n" +
                "            text-transform: uppercase;\n" +
                "            letter-spacing: 0.1em;\n" +
                "        }\n" +
                "        @media (min-width: 768px) {\n" +
                "            .section-header { font-size: 1.75rem; }\n" +
                "        }\n" +
                "        /* Professional status badges */\n" +
                "        /* Compact professional status badges for report layout */\n" +
                "        .status-open {\n" +
                "            background: linear-gradient(135deg, #EF4444 0%, #DC2626 100%);\n" +
                "            color: white;\n" +
                "            font-weight: 700;\n" +
                "            padding: 0.25rem 0.75rem;\n" +
                "            border-radius: 0.375rem;\n" +
                "            border: 1px solid #EF4444;\n" +
                "            box-shadow: 0 2px 8px rgba(239, 68, 68, 0.2);\n" +
                "            text-shadow: 0 1px 2px rgba(0,0,0,0.5);\n" +
                "            font-size: 0.75rem;\n" +
                "            display: inline-block;\n" +
                "            white-space: nowrap;\n" +
                "        }\n" +
                "        .status-closed {\n" +
                "            background: linear-gradient(135deg, #10B981 0%, #059669 100%);\n" +
                "            color: white;\n" +
                "            font-weight: 700;\n" +
                "            padding: 0.25rem 0.75rem;\n" +
                "            border-radius: 0.375rem;\n" +
                "            border: 1px solid #10B981;\n" +
                "            box-shadow: 0 2px 8px rgba(16, 185, 129, 0.2);\n" +
                "            text-shadow: 0 1px 2px rgba(0,0,0,0.5);\n" +
                "            font-size: 0.75rem;\n" +
                "            display: inline-block;\n" +
                "            white-space: nowrap;\n" +
                "        }\n" +
                "        /* Professional card styling */\n" +
                "        .professional-card {\n" +
                "            background: linear-gradient(135deg, #ffffff 0%, #f8fafc 100%);\n" +
                "            border: 1px solid #e2e8f0;\n" +
                "            border-radius: 1rem;\n" +
                "            box-shadow: 0 10px 25px rgba(0,0,0,0.1), 0 4px 10px rgba(0,0,0,0.05);\n" +
                "            transition: all 0.3s ease;\n" +
                "            position: relative;\n" +
                "            overflow: hidden;\n" +
                "        }\n" +
                "        .professional-card::before {\n" +
                "            content: '';\n" +
                "            position: absolute;\n" +
                "            top: 0;\n" +
                "            left: 0;\n" +
                "            right: 0;\n" +
                "            height: 4px;\n" +
                "            background: linear-gradient(90deg, var(--color-blue), #2563eb, #3b82f6);\n" +
                "        }\n" +
                "        .professional-card:hover {\n" +
                "            transform: translateY(-2px);\n" +
                "            box-shadow: 0 20px 40px rgba(0,0,0,0.15), 0 8px 16px rgba(0,0,0,0.1);\n" +
                "        }\n" +
                "        /* Enhanced border highlighters */\n" +
                "        .border-highlight-critical {\n" +
                "            border-left: 6px solid #EF4444;\n" +
                "            box-shadow: inset 0 0 0 1px rgba(239, 68, 68, 0.1), 0 0 20px rgba(239, 68, 68, 0.1);\n" +
                "        }\n" +
                "        .border-highlight-high {\n" +
                "            border-left: 6px solid #F97316;\n" +
                "            box-shadow: inset 0 0 0 1px rgba(249, 115, 22, 0.1), 0 0 20px rgba(249, 115, 22, 0.1);\n" +
                "        }\n" +
                "        .border-highlight-medium {\n" +
                "            border-left: 6px solid #FACC15;\n" +
                "            box-shadow: inset 0 0 0 1px rgba(250, 204, 21, 0.1), 0 0 20px rgba(250, 204, 21, 0.1);\n" +
                "        }\n" +
                "        .border-highlight-low {\n" +
                "            border-left: 6px solid #A1A1AA;\n" +
                "            box-shadow: inset 0 0 0 1px rgba(161, 161, 170, 0.1), 0 0 20px rgba(161, 161, 170, 0.1);\n" +
                "        }\n" +
                "        .border-highlight-info {\n" +
                "            border-left: 6px solid #10B981;\n" +
                "            box-shadow: inset 0 0 0 1px rgba(16, 185, 129, 0.1), 0 0 20px rgba(16, 185, 129, 0.1);\n" +
                "        }\n" +
                "        /* Detailed observation */\n" +
                "        .detailed-observation { margin-bottom: 2rem; }\n" +
                "        /* Risk bar */\n" +
                "        .risk-bar-critical { background-color: #EF4444; }\n" +
                "        .risk-bar-high { background-color: #F97316; }\n" +
                "        .risk-bar-medium { background-color: #FACC15; }\n" +
                "        .risk-bar-low { background-color: #A1A1AA; }\n" +
                "        .risk-bar-info { background-color: #10B981; }\n" +
                "        /* Status classes */\n" +
                "        .bg-green-100 { background-color: #DCFCE7; }\n" +
                "        .bg-red-100 { background-color: #FEE2E2; }\n" +
                "        .text-green-700 { color: #047857; }\n" +
                "        .text-red-700 { color: #B91C1C; }\n" +
                "        .border-green-500 { border-color: #10B981; }\n" +
                "        .border-red-500 { border-color: #EF4444; }\n" +
                "        /* Severity border classes */\n" +
                "        .border-red-500 { border-color: #ef4444; }\n" +
                "        .border-orange-500 { border-color: #f97316; }\n" +
                "        .border-yellow-500 { border-color: #facc15; }\n" +
                "        .border-blue-500 { border-color: #3b82f6; }\n" +
                "        .border-gray-500 { border-color: #6b7280; }\n" +
                "        /* Code element */\n" +
                "        code { font-family: 'Roboto Mono', 'Courier New', monospace; background-color: #f3f4f6; padding: 0.125rem 0.25rem; border-radius: 0.25rem; font-size: 0.875rem; }\n" +
                "        /* Inline block */\n" +
                "        .inline-block { display: inline-block; }\n" +
                "        /* Font mono */\n" +
                "        .font-mono { font-family: 'Roboto Mono', 'Courier New', monospace; }\n" +
                "        /* Signature display */\n" +
                "        .max-h-16 { max-height: 4rem; }\n" +
                "        .max-w-40 { max-width: 10rem; }\n" +
                "        .object-contain { object-fit: contain; }\n" +
                "        /* Footer */\n" +
                "        .bottom-0 { bottom: 0; }\n" +
                "        .z-50 { z-index: 50; }\n" +
                "        /* Print styles */\n" +
                "        @media print {\n" +
                "            .page-break-after { page-break-after: always; }\n" +
                "            .page-break-before { page-break-before: always; }\n" +
                "        }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body class=\"report-bg min-h-screen\">\n" +
                "    <div class=\"fixed top-0 left-0 w-full h-1 bg-blue-accent shadow-lg shadow-blue-500/50 z-50\"></div>\n" +
                "    <div class=\"max-w-4xl mx-auto p-4 sm:p-8 space-y-8 sm:space-y-12\">\n" +
                "        <header class=\"h-auto pb-16 sm:pb-32 pt-16 border-b border-gray-300/50 page-break-after\">\n" +
                "            <div class=\"flex justify-between items-center mb-16 sm:mb-24\">\n" +
                "                <h2 class=\"text-xs uppercase tracking-[0.3em] font-semibold text-gray-400\">REPORT ID: {{REPORT_ID}}</h2>\n" +
                "                <div class=\"text-right\">\n" +
                "                    <span class=\"text-xl sm:text-3xl font-black blue-accent tracking-[0.4em]\">D E F E C T R I X</span>\n" +
                "                    <p class=\"text-xs sm:text-sm text-gray-500 tracking-wider\">CYBERSECURITY INTELLIGENCE PLATFORM</p>\n" +
                "                </div>\n" +
                "            </div>\n" +
                "            <h1 class=\"text-5xl sm:text-7xl lg:text-8xl font-black mb-0 tracking-tight text-gray-700 text-center\">{{CLIENT_ORGANIZATION}}</h1>\n" +
                "            <h1 class=\"text-5xl sm:text-7xl lg:text-8xl font-black mb-10 sm:mb-16 tracking-tight blue-accent text-center\">VAPT REPORT</h1>\n" +
                "            <div class=\"grid grid-cols-1 md:grid-cols-3 gap-6 sm:gap-10 text-lg font-normal border-t-2 blue-border pt-6\">\n" +
                "                <div>\n" +
                "                    <p class=\"text-gray-500 uppercase tracking-wider mb-1 text-sm\">Target Application</p>\n" +
                "                    <p class=\"text-2xl sm:text-3xl font-bold text-gray-800\">{{TARGET_APPLICATION}}</p>\n" +
                "                </div>\n" +
                "                <div>\n" +
                "                    <p class=\"text-gray-500 uppercase tracking-wider mb-1 text-sm\">Client Organization</p>\n" +
                "                    <p class=\"text-2xl sm:text-3xl font-bold text-gray-800\">{{CLIENT_ORGANIZATION}}</p>\n" +
                "                </div>\n" +
                "                <div>\n" +
                "                    <p class=\"text-gray-500 uppercase tracking-wider mb-1 text-sm\">Date Issued</p>\n" +
                "                    <p class=\"text-2xl sm:text-3xl font-bold text-gray-800\">{{DATE_ISSUED}}</p>\n" +
                "                </div>\n" +
                "            </div>\n" +
                "        </header>\n" +
                "        <section class=\"mt-8 pt-8\">\n" +
                "            <h2 class=\"section-header\">1.0 Document Attributes</h2>\n" +
                "            <div class=\"bg-gray-100 rounded-lg p-4 sm:p-6 mt-6 sm:mt-8 border-l-4 blue-border shadow-xl shadow-blue-500/5\">\n" +
                "                <div class=\"grid grid-cols-2 md:grid-cols-5 divide-x divide-gray-300\">\n" +
                "                    <div class=\"flex flex-col pr-4 text-center py-2\">\n" +
                    "                        <span class=\"text-xs uppercase text-gray-500\">Version</span>\n" +
                    "                        <span class=\"text-xl sm:text-2xl font-black blue-accent\">{{VERSION}}</span>\n" +
                    "                    </div>\n" +
                "                    <div class=\"flex flex-col px-4 text-center py-2\">\n" +
                    "                        <span class=\"text-xs uppercase text-gray-500\">Assessment Period</span>\n" +
                    "                        <span class=\"text-sm sm:text-base text-gray-700\">{{ASSESSMENT_PERIOD}}</span>\n" +
                    "                    </div>\n" +
                "                    <div class=\"flex flex-col px-4 text-center py-2\">\n" +
                    "                        <span class=\"text-xs uppercase text-gray-500\">Prepared By</span>\n" +
                    "                        <span class=\"text-sm sm:text-base text-gray-700\">{{PREPARED_BY}}</span>\n" +
                    "                    </div>\n" +
                "                    <div class=\"flex flex-col px-4 text-center py-2\">\n" +
                    "                        <span class=\"text-xs uppercase text-gray-500\">Reviewed By</span>\n" +
                    "                        <span class=\"text-sm sm:text-base text-gray-700\">{{REVIEWED_BY}}</span>\n" +
                    "                    </div>\n" +
                "                    <div class=\"flex flex-col pl-4 text-center py-2\">\n" +
                    "                        <span class=\"text-xs uppercase text-gray-500\">Submitted To</span>\n" +
                    "                        <span class=\"text-sm sm:text-base text-gray-700\">{{SUBMITTED_TO}}</span>\n" +
                    "                    </div>\n" +
                "                </div>\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <section class=\"mt-12 pt-12 border-t border-gray-300\">\n" +
                "            <h2 class=\"section-header\">2.0 Executive Summary</h2>\n" +
                "            <div class=\"mt-8 space-y-8\">\n" +
                "                <div class=\"bg-gray-50 p-6 sm:p-10 rounded-lg shadow-2xl shadow-blue-500/5 border border-blue-border/20\">\n" +
                "                    <h3 class=\"text-2xl sm:text-3xl font-black text-gray-800 mb-4 sm:mb-6 border-b border-gray-300 pb-2 text-center\">Overall Risk Posture</h3>\n" +
                "                    <div class=\"flex flex-col md:flex-row items-center md:space-x-12 space-y-8 md:space-y-0\">\n" +
                "                        <div class=\"w-full md:w-1/4 text-center\">\n" +
                "                            <p class=\"text-lg font-medium uppercase text-gray-500 tracking-wider\">Final Risk Rating</p>\n" +
                "                            <span class=\"inline-block px-8 py-2 sm:py-3 rounded-md font-extrabold text-2xl sm:text-3xl tracking-widest {{RISK_CLASS}} mt-3 shadow-xl shadow-orange-500/50\">{{FINAL_RISK}}</span>\n" +
                "                        </div>\n" +
                "                        <div class=\"w-full md:w-3/4\">\n" +
                "                            <p class=\"text-base sm:text-lg font-light italic mb-6 border-l-4 border-gray-400 pl-4 text-gray-700\">\"The application's overall risk posture is <span class=\"blue-accent font-black\">{{OVERALL_RISK}}</span>. {{RISK_DESCRIPTION}}\"</p>\n" +
                "                            <div class=\"h-4 bg-gray-300 rounded-lg overflow-hidden shadow-inner\">\n" +
                "                                <div class=\"h-full {{RISK_BAR_CLASS}}\" style=\"width: {{RISK_PERCENTAGE}}%;\"></div>\n" +
                "                            </div>\n" +
                "                            <div class=\"flex justify-between text-sm mt-2 text-gray-500 font-semibold\">\n" +
                "                                <span>SAFE</span>\n" +
                "                                <span>LOW</span>\n" +
                "                                <span>MEDIUM</span>\n" +
                "                                <span class=\"font-bold blue-accent\">{{RISK_PERCENTAGE}}% ({{FINAL_RISK}})</span>\n" +
                "                                <span>CRITICAL</span>\n" +
                "                            </div>\n" +
                "                        </div>\n" +
                "                    </div>\n" +
                "                </div>\n" +
                "                <div class=\"grid grid-cols-1 md:grid-cols-2 gap-6 sm:gap-8\">\n" +
                "                    <div class=\"blue-bg-light p-6 rounded-lg border border-blue-border/50\">\n" +
                "                        <h4 class=\"text-xl font-bold blue-accent mb-3 tracking-wide text-center\">Scope & Approach</h4>\n" +
                "                        <ul class=\"space-y-3 text-sm text-gray-700\">\n" +
                "                            <li class=\"flex items-center\"><span class=\"mr-3 font-black text-gray-500\">TARGET:</span> <span>{{TARGET}}</span></li>\n" +
                "                            <li class=\"flex items-center\"><span class=\"mr-3 font-black text-gray-500\">METHODOLOGY:</span> <span>{{METHODOLOGY}}</span></li>\n" +
                "                        </ul>\n" +
                "                    </div>\n" +
                "                    <div class=\"blue-bg-light p-6 rounded-lg border border-blue-border/50\">\n" +
                "                        <h4 class=\"text-xl font-bold blue-accent mb-3 tracking-wide text-center\">Key Highlights</h4>\n" +
                "                        <ul class=\"space-y-3 text-sm text-gray-700\">\n" +
                "                            <li class=\"flex items-center\"><span class=\"mr-3 text-green-600 font-black\">&#9989; FULL SCOPE:</span> <span>{{FULL_SCOPE}}</span></li>\n" +
                "                            <li class=\"flex items-center\"><span class=\"mr-3 text-red-600 font-black\">&#128165; HIGH IMPACT:</span> <span>{{HIGH_IMPACT}}</span></li>\n" +
                "                            <li class=\"flex items-center\"><span class=\"mr-3 text-yellow-600 font-black\">&#128680; FLAW TYPE:</span> <span>{{FLAW_TYPE}}</span></li>\n" +
                "                        </ul>\n" +
                "                    </div>\n" +
                "                </div>\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <section class=\"mt-12 pt-12 border-t border-gray-300\">\n" +
                "            <h2 class=\"section-header\">3.0 Auditing Scope & Timeframe</h2>\n" +
                "            <div class=\"grid grid-cols-1 md:grid-cols-2 gap-8 sm:gap-10 mt-6 sm:mt-8\">\n" +
                "                <div class=\"bg-gray-100 p-6 rounded-lg border border-gray-300 shadow-xl\">\n" +
                "                    <h3 class=\"text-xl font-bold blue-accent mb-5 text-center\">Auditing Scope</h3>\n" +
                "                    <div class=\"space-y-3 font-semibold text-sm text-gray-700\">\n" +
                "                        <div class=\"flex justify-between border-b border-gray-300 pb-2\"><span class=\"text-gray-500\">Client:</span> <span>{{CLIENT_NAME}}</span></div>\n" +
                "                        <div class=\"flex justify-between border-b border-gray-300 pb-2\"><span class=\"text-gray-500\">Asset Type:</span> <span>{{ASSET_TYPE}}</span></div>\n" +
                "                        <div class=\"flex justify-between border-b border-gray-300 pb-2\"><span class=\"text-gray-500\">Environment:</span> <span>{{ENVIRONMENT}}</span></div>\n" +
                "                        <div class=\"flex justify-between\"><span class=\"text-gray-500\">URLs / IPs:</span> <code class=\"blue-accent text-sm\">{{URLS}}</code></div>\n" +
                "                    </div>\n" +
                "                </div>\n" +
                "                <div class=\"bg-gray-100 p-6 rounded-lg border border-gray-300 shadow-xl\">\n" +
                "                    <h3 class=\"text-xl font-bold blue-accent mb-5 text-center\">Project Timeframe</h3>\n" +
                "                    <div class=\"space-y-3 font-semibold text-sm text-gray-700\">\n" +
                "                        <div class=\"flex justify-between border-b border-gray-300 pb-2\"><span class=\"text-gray-500\">Start Date:</span> <span>{{START_DATE}}</span></div>\n" +
                "                        <div class=\"flex justify-between border-b border-gray-300 pb-2\"><span class=\"text-gray-500\">End Date:</span> <span>{{END_DATE}}</span></div>\n" +
                "                        <div class=\"flex justify-between border-b border-gray-300 pb-2\"><span class=\"text-gray-500\">Total Days:</span> <span>{{TOTAL_DAYS}}</span></div>\n" +
                "                        <div class=\"flex justify-between\"><span class=\"text-gray-500\">Testers:</span> <span>{{TESTERS}}</span></div>\n" +
                "                    </div>\n" +
                "                </div>\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <section class=\"mt-12 pt-12 border-t border-gray-300 page-break-after\">\n" +
                "            <h2 class=\"section-header\">4.0 Methodologies & Standards</h2>\n" +
                "            <div class=\"grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-4 sm:gap-6 mt-6 sm:mt-8\">\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border-t-8 blue-border shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#128274;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">OWASP</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Web App Project</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border-t-8 blue-border shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#128221;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">PTES</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Execution Standard</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border-t-8 blue-border shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#128225;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">OSSTMM</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Testing Manual</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border-t-8 blue-border shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#127760;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">WSTG</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Security Guide</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border-t-8 blue-border shadow-xl hover:shadow-blue-500/30 transition duration-300 hidden sm:block lg:block\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#127963;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">NIST</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">SP 800-115</p>\n" +
                "                </div>\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <section class=\"mt-12 pt-12 border-t border-gray-300\">\n" +
                "            <h2 class=\"section-header\">5.0 Risk Ratings and Threat Level</h2>\n" +
                "            <div class=\"mt-8 space-y-4\">\n" +
                "                <div class=\"py-4 px-6 font-black severity-critical text-center text-white\">CRITICAL<br><span class=\"text-sm font-normal\">Immediate and Catastrophic impact. Leads to full system compromise or complete data loss. Ex: Remote Code Execution.</span></div>\n" +
                "                <div class=\"py-4 px-6 font-black severity-high text-center text-white\">HIGH<br><span class=\"text-sm font-normal\">Significant CIA impact. Allows unauthorized access to sensitive data, privilege escalation, or full system control. Ex: SQL Injection, Broken Access Control.</span></div>\n" +
                "                <div class=\"py-4 px-6 font-black severity-medium text-center\">MEDIUM<br><span class=\"text-sm font-normal text-gray-800\">Moderate impact. Requires specific conditions to be exploitable; minor operational disruption. Ex: Stored XSS.</span></div>\n" +
                "                <div class=\"py-4 px-6 font-black severity-low text-center text-white\">LOW<br><span class=\"text-sm font-normal\">Minor issue. Suggests security hygiene improvement. Minimal direct risk. Ex: Missing Security Headers.</span></div>\n" +
                "                <div class=\"py-4 px-6 font-black severity-info text-center text-white\">INFO<br><span class=\"text-sm font-normal\">Observation/Best Practice. A suggestion for future hardening or configuration improvement.</span></div>\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <section class=\"mt-12 pt-12 border-t border-gray-300 page-break-after\">\n" +
                "            <h2 class=\"section-header\">6.0 Vulnerability Summary</h2>\n" +
                "            <div class=\"bg-gray-100 p-6 sm:p-8 rounded-lg border-t-4 blue-border shadow-xl shadow-blue-500/10 mt-8\">\n" +
                "                    <h3 class=\"text-xl font-black blue-accent mb-6\">Findings by Severity</h3>\n" +
                "                    <div class=\"space-y-6\">\n" +
                "                        <div class=\"flex items-center\">\n" +
                "                            <span class=\"w-20 text-right text-sm severity-critical px-2 py-1 rounded-l-md mr-4\">CRITICAL ({{CRITICAL_COUNT}})</span>\n" +
                "                            <div class=\"w-full h-8 bg-gray-300 rounded-r-md overflow-hidden\">\n" +
                "                                <div class=\"h-full severity-critical\" style=\"width: {{CRITICAL_PERCENTAGE}}%;\"></div>\n" +
                "                            </div>\n" +
                "                        </div>\n" +
                "                        <div class=\"flex items-center\">\n" +
                "                            <span class=\"w-20 text-right text-sm severity-high px-2 py-1 rounded-l-md mr-4\">HIGH ({{HIGH_COUNT}})</span>\n" +
                "                            <div class=\"w-full h-8 bg-gray-300 rounded-r-md overflow-hidden\">\n" +
                "                                <div class=\"h-full severity-high\" style=\"width: {{HIGH_PERCENTAGE}}%;\"></div>\n" +
                "                            </div>\n" +
                "                        </div>\n" +
                "                        <div class=\"flex items-center\">\n" +
                "                            <span class=\"w-20 text-right text-sm severity-medium px-2 py-1 rounded-l-md mr-4\">MEDIUM ({{MEDIUM_COUNT}})</span>\n" +
                "                            <div class=\"w-full h-8 bg-gray-300 rounded-r-md overflow-hidden\">\n" +
                "                                <div class=\"h-full severity-medium\" style=\"width: {{MEDIUM_PERCENTAGE}}%;\"></div>\n" +
                "                            </div>\n" +
                "                        </div>\n" +
                "                        <div class=\"flex items-center\">\n" +
                "                            <span class=\"w-20 text-right text-sm severity-low px-2 py-1 rounded-l-md mr-4\">LOW ({{LOW_COUNT}})</span>\n" +
                "                            <div class=\"w-full h-8 bg-gray-300 rounded-r-md overflow-hidden\">\n" +
                "                                <div class=\"h-full severity-low\" style=\"width: {{LOW_PERCENTAGE}}%;\"></div>\n" +
                "                            </div>\n" +
                "                        </div>\n" +
                "                        <div class=\"flex items-center\">\n" +
                "                            <span class=\"w-20 text-right text-sm severity-info px-2 py-1 rounded-l-md mr-4\">INFO ({{INFO_COUNT}})</span>\n" +
                "                            <div class=\"w-full h-8 bg-gray-300 rounded-r-md overflow-hidden\">\n" +
                "                                <div class=\"h-full severity-info\" style=\"width: {{INFO_PERCENTAGE}}%;\"></div>\n" +
                "                            </div>\n" +
                "                        </div>\n" +
                "                    </div>\n" +
                "                </div>\n" +
                "            <div class=\"mt-10 sm:mt-12\">\n" +
                "                <h3 class=\"text-xl font-black blue-accent mb-4\">Summary of Findings</h3>\n" +
                "                <table class=\"w-full text-left border-collapse rounded-md overflow-hidden shadow-xl text-sm\">\n" +
                "                    <thead class=\"bg-gray-700 text-white\">\n" +
                "                        <tr>\n" +
                "                            <th class=\"p-3 sm:p-4\">ID</th>\n" +
                "                            <th class=\"p-3 sm:p-4\">Vulnerability Name</th>\n" +
                "                            <th class=\"p-3 sm:p-4 text-center\">Severity</th>\n" +
                "                            <th class=\"p-3 sm:p-4 text-center\">Status</th>\n" +
                "                        </tr>\n" +
                "                    </thead>\n" +
                "                    <tbody class=\"bg-white text-gray-800\">\n" +
                "                        {{HIGH_RISK_FINDINGS_ROWS}}\n" +
                "                    </tbody>\n" +
                "                </table>\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <section class=\"mt-12 pt-12 border-t border-gray-300\">\n" +
                "            <h2 class=\"section-header\">7.0 Detailed Observations</h2>\n" +
                "            <div class=\"mt-8 space-y-12\">\n" +
                "                {{DETAILED_OBSERVATIONS}}\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <section class=\"mt-12 pt-12 border-t border-gray-300\">\n" +
                "            <h2 class=\"section-header\">8.0 Cybersecurity Toolchain</h2>\n" +
                "            <div class=\"grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4 sm:gap-6 mt-6 sm:mt-8\">\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border border-gray-300 shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#128274;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">Burp Suite</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Proxy/Scanner</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border border-gray-300 shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#128225;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">Nmap</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Port Enumeration</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border border-gray-300 shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#9881;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">Nessus</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Vulnerability Scanner</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border border-gray-300 shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#127760;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">OWASP ZAP</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Community Scanner</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border border-gray-300 shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#128163;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">Metasploit</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Exploitation Framework</p>\n" +
                "                </div>\n" +
                "                <div class=\"bg-white p-4 rounded-md text-center border border-gray-300 shadow-xl hover:shadow-blue-500/30 transition duration-300\">\n" +
                "                    <span class=\"text-3xl sm:text-4xl block mb-1 blue-accent\">&#128220;</span>\n" +
                "                    <p class=\"text-sm font-extrabold text-gray-800\">Custom Scripts</p>\n" +
                "                    <p class=\"text-xs text-gray-500\">Targeted Automation</p>\n" +
                "                </div>\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <section class=\"mt-12 pt-12 border-t border-gray-300\">\n" +
                "            <h2 class=\"section-header\">9.0 Report Sign-off & Acceptance</h2>\n" +
                "            <div class=\"grid grid-cols-1 md:grid-cols-3 gap-8 sm:gap-10 mt-8 p-6 sm:p-10 bg-gray-100 rounded-lg border-t-4 blue-border shadow-2xl shadow-blue-500/10\">\n" +
                "                <div class=\"flex flex-col items-center space-y-4 text-center\">\n" +
                "                    <p class=\"text-lg font-bold blue-accent border-b border-gray-400 pb-2 w-full\">Prepared By (Lead Tester)</p>\n" +
                "                    <div class=\"h-20 flex items-center justify-center w-full border-2 border-dashed border-gray-300 bg-white rounded-md\">\n" +
                "                        <img src=\"{{PREPARED_BY_SIGNATURE}}\" alt=\"Prepared By Signature\" class=\"max-h-16 max-w-40 object-contain\" style=\"display: {{PREPARED_BY_SIGNATURE_DISPLAY}};\">\n" +
                "                        <span class=\"text-xs text-gray-500\" style=\"display: {{PREPARED_BY_SIGNATURE_PLACEHOLDER_DISPLAY}};\">[Signature Placeholder]</span>\n" +
                "                    </div>\n" +
                "                    <p class=\"font-black text-gray-800 text-lg\">{{PREPARED_BY}}</p>\n" +
                "                    <p class=\"text-sm text-gray-500\">Date: {{PREPARED_BY_DATE}}</p>\n" +
                "                </div>\n" +
                "                <div class=\"flex flex-col items-center space-y-4 text-center\">\n" +
                "                    <p class=\"text-lg font-bold blue-accent border-b border-gray-400 pb-2 w-full\">Reviewed By (Senior Consultant)</p>\n" +
                "                    <div class=\"h-20 flex items-center justify-center w-full border-2 border-dashed border-gray-300 bg-white rounded-md\">\n" +
                "                        <img src=\"{{REVIEWED_BY_SIGNATURE}}\" alt=\"Reviewed By Signature\" class=\"max-h-16 max-w-40 object-contain\" style=\"display: {{REVIEWED_BY_SIGNATURE_DISPLAY}};\">\n" +
                "                        <span class=\"text-xs text-gray-500\" style=\"display: {{REVIEWED_BY_SIGNATURE_PLACEHOLDER_DISPLAY}};\">[Signature Placeholder]</span>\n" +
                "                    </div>\n" +
                "                    <p class=\"font-black text-gray-800 text-lg\">{{REVIEWED_BY}}</p>\n" +
                "                    <p class=\"text-sm text-gray-500\">Date: {{REVIEWED_BY_DATE}}</p>\n" +
                "                </div>\n" +
                "                <div class=\"flex flex-col items-center space-y-4 text-center\">\n" +
                "                    <p class=\"text-lg font-bold blue-accent border-b border-gray-400 pb-2 w-full\">Approved By (Client Representative)</p>\n" +
                "                    <div class=\"h-20 flex items-center justify-center w-full border-2 border-dashed border-gray-300 bg-white rounded-md\">\n" +
                "                        <img src=\"{{APPROVED_BY_SIGNATURE}}\" alt=\"Approved By Signature\" class=\"max-h-16 max-w-40 object-contain\" style=\"display: {{APPROVED_BY_SIGNATURE_DISPLAY}};\">\n" +
                "                        <span class=\"text-xs text-gray-500\" style=\"display: {{APPROVED_BY_SIGNATURE_PLACEHOLDER_DISPLAY}};\">[Signature Placeholder]</span>\n" +
                "                    </div>\n" +
                "                    <p class=\"font-black text-gray-800 text-lg\">{{APPROVED_BY}}</p>\n" +
                "                    <p class=\"text-sm text-gray-500\">Date: {{APPROVED_BY_DATE}}</p>\n" +
                "                </div>\n" +
                "            </div>\n" +
                "        </section>\n" +
                "        <footer class=\"mt-20 pt-8 border-t border-gray-300/50 text-center\">\n" +
                "            <p class=\"text-xs uppercase tracking-widest text-gray-500\">Defectrix - Cybersecurity Intelligence Platform</p>\n" +
                "            <p class=\"text-xs text-gray-600\">&copy; Ramjee Pentakota &copy; All Rights Reserved</p>\n" +
                "        </footer>\n" +
                "    </div>\n" +
                "    <div class=\"fixed bottom-0 left-0 w-full h-1 bg-blue-accent shadow-lg shadow-blue-500/50 z-50\"></div>\n" +
                "</body>\n" +
                "</html>";
    }

    private String populateHtmlTemplate(String template, VaptReport report, List<VaptTestCase> allTestCases, Map<String, Long> severityCounts) {
        String result = template;

        // Basic report info
        result = result.replace("{{REPORT_ID}}", "2025-VAPT-" + report.getId());
        result = result.replace("{{TARGET_APPLICATION}}", report.getApplication().getApplicationName());
        result = result.replace("{{CLIENT_ORGANIZATION}}", report.getClient().getClientName());
        result = result.replace("{{DATE_ISSUED}}", LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
        result = result.replace("{{VERSION}}", report.getReportVersion() != null ? report.getReportVersion() : "1.0");
        result = result.replace("{{ASSESSMENT_PERIOD}}", formatAssessmentPeriod(report));

        // Add expiry date information
        if (report.getExpiryDate() != null) {
            result = result.replace("{{EXPIRY_DATE}}", report.getExpiryDate().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
            boolean isExpired = isReportExpired(report);
            result = result.replace("{{EXPIRY_STATUS}}", isExpired ? "EXPIRED" : "VALID");
            result = result.replace("{{EXPIRY_STATUS_CLASS}}", isExpired ? "text-red-600" : "text-green-600");
        } else {
            result = result.replace("{{EXPIRY_DATE}}", "N/A");
            result = result.replace("{{EXPIRY_STATUS}}", "UNKNOWN");
            result = result.replace("{{EXPIRY_STATUS_CLASS}}", "text-gray-500");
        }
        result = result.replace("{{PREPARED_BY}}", report.getPreparedBy() != null ? report.getPreparedBy() : "Admin");
        result = result.replace("{{REVIEWED_BY}}", report.getReviewedBy() != null ? report.getReviewedBy() : "Security Team Lead");
        result = result.replace("{{SUBMITTED_TO}}", report.getSubmittedTo() != null ? report.getSubmittedTo() : report.getClient().getClientName());

        // Risk calculations
        String overallRisk = calculateOverallRisk(severityCounts);
        result = result.replace("{{FINAL_RISK}}", overallRisk);
        result = result.replace("{{OVERALL_RISK}}", overallRisk);
        result = result.replace("{{RISK_CLASS}}", getRiskClass(overallRisk));
        result = result.replace("{{RISK_BAR_CLASS}}", getRiskBarClass(overallRisk));
        result = result.replace("{{RISK_PERCENTAGE}}", String.valueOf(getRiskPercentage(overallRisk)));
        result = result.replace("{{RISK_DESCRIPTION}}", getRiskDescription(overallRisk));

        // Scope and approach
        result = result.replace("{{TARGET}}", report.getApplication().getApplicationName());
        result = result.replace("{{METHODOLOGY}}", report.getApproach() != null ? report.getApproach() : "Black Box Testing Methodology");
        result = result.replace("{{FULL_SCOPE}}", "Assessment Completed");
        result = result.replace("{{HIGH_IMPACT}}", severityCounts.getOrDefault("HIGH", 0L) + " High Severity Issues Found");
        result = result.replace("{{FLAW_TYPE}}", "Injection & Authorization Flaws");

        // Auditing scope
        result = result.replace("{{CLIENT_NAME}}", report.getClient().getClientName());
        result = result.replace("{{ASSET_TYPE}}", report.getAssetType() != null ? report.getAssetType() : "Web Application");
        result = result.replace("{{ENVIRONMENT}}", report.getApplication().getEnvironment().toString());
        result = result.replace("{{URLS}}", report.getUrls() != null ? report.getUrls() : report.getApplication().getApplicationName());

        // Project timeframe
        result = result.replace("{{START_DATE}}", report.getStartDate() != null ? report.getStartDate().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")) : "N/A");
        result = result.replace("{{END_DATE}}", report.getEndDate() != null ? report.getEndDate().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")) : LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
        // Calculate total days dynamically if both dates are available
        String totalDaysDisplay = "7 (1 Tester Week)"; // default
        if (report.getStartDate() != null && report.getEndDate() != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(report.getStartDate(), report.getEndDate()) + 1;
            totalDaysDisplay = days + " Days";
        } else if (report.getTotalDays() != null) {
            totalDaysDisplay = report.getTotalDays() + " Days";
        }
        result = result.replace("{{TOTAL_DAYS}}", totalDaysDisplay);
        result = result.replace("{{TESTERS}}", report.getTesters() != null ? report.getTesters() : "Admin");

        // Vulnerability summary
        result = result.replace("{{HIGH_COUNT}}", String.valueOf(severityCounts.getOrDefault("HIGH", 0L)));
        result = result.replace("{{CRITICAL_COUNT}}", String.valueOf(severityCounts.getOrDefault("CRITICAL", 0L)));
        result = result.replace("{{MEDIUM_COUNT}}", String.valueOf(severityCounts.getOrDefault("MEDIUM", 0L)));
        result = result.replace("{{LOW_COUNT}}", String.valueOf(severityCounts.getOrDefault("LOW", 0L)));
        result = result.replace("{{INFO_COUNT}}", String.valueOf(severityCounts.getOrDefault("INFO", 0L)));

        long totalHigh = severityCounts.getOrDefault("HIGH", 0L);
        result = result.replace("{{HIGH_PERCENTAGE}}", totalHigh > 0 ? "100" : "0");
        result = result.replace("{{CRITICAL_PERCENTAGE}}", severityCounts.getOrDefault("CRITICAL", 0L) > 0 ? "100" : "0");
        result = result.replace("{{MEDIUM_PERCENTAGE}}", severityCounts.getOrDefault("MEDIUM", 0L) > 0 ? "100" : "0");
        result = result.replace("{{LOW_PERCENTAGE}}", severityCounts.getOrDefault("LOW", 0L) > 0 ? "100" : "0");
        result = result.replace("{{INFO_PERCENTAGE}}", severityCounts.getOrDefault("INFO", 0L) > 0 ? "100" : "0");

        // High risk findings table - Show ALL high-risk findings (OPEN and CLOSED)
        result = result.replace("{{HIGH_RISK_FINDINGS_ROWS}}", generateHighRiskFindingsRows(allTestCases));

        // Detailed observations - Show ALL test cases (OPEN and CLOSED)
        result = result.replace("{{DETAILED_OBSERVATIONS}}", generateDetailedObservations(allTestCases));

        // Sign-off
        result = result.replace("{{APPROVED_BY}}", report.getApprovedBy() != null ? report.getApprovedBy() : report.getClient().getClientName());

        // Sign-off dates - all based on report generated date
        String reportGeneratedDate = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
        result = result.replace("{{PREPARED_BY_DATE}}", reportGeneratedDate);
        result = result.replace("{{REVIEWED_BY_DATE}}", reportGeneratedDate);
        result = result.replace("{{APPROVED_BY_DATE}}", reportGeneratedDate);

        // Signatures - load from file system if available
        String preparedBySignature = getSignatureImageData(report.getId(), "preparedBy");
        String reviewedBySignature = getSignatureImageData(report.getId(), "reviewedBy");
        String approvedBySignature = getSignatureImageData(report.getId(), "approvedBy");

        result = result.replace("{{PREPARED_BY_SIGNATURE}}", preparedBySignature);
        result = result.replace("{{REVIEWED_BY_SIGNATURE}}", reviewedBySignature);
        result = result.replace("{{APPROVED_BY_SIGNATURE}}", approvedBySignature);

        // Display logic for signatures and placeholders
        result = result.replace("{{PREPARED_BY_SIGNATURE_DISPLAY}}", preparedBySignature.isEmpty() ? "none" : "block");
        result = result.replace("{{PREPARED_BY_SIGNATURE_PLACEHOLDER_DISPLAY}}", preparedBySignature.isEmpty() ? "block" : "none");

        result = result.replace("{{REVIEWED_BY_SIGNATURE_DISPLAY}}", reviewedBySignature.isEmpty() ? "none" : "block");
        result = result.replace("{{REVIEWED_BY_SIGNATURE_PLACEHOLDER_DISPLAY}}", reviewedBySignature.isEmpty() ? "block" : "none");

        result = result.replace("{{APPROVED_BY_SIGNATURE_DISPLAY}}", approvedBySignature.isEmpty() ? "none" : "block");
        result = result.replace("{{APPROVED_BY_SIGNATURE_PLACEHOLDER_DISPLAY}}", approvedBySignature.isEmpty() ? "block" : "none");

        return result;
    }

    private String formatAssessmentPeriod(VaptReport report) {
        if (report.getStartDate() != null && report.getEndDate() != null) {
            return report.getStartDate().format(DateTimeFormatter.ofPattern("MMM dd")) + " - " +
                   report.getEndDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy"));
        }
        return "Nov 04 – Nov 11, 2025";
    }

    private String getRiskClass(String risk) {
        switch (risk.toLowerCase()) {
            case "critical risk": return "severity-critical";
            case "high risk": return "severity-high";
            case "medium risk": return "severity-medium";
            case "low risk": return "severity-low";
            default: return "severity-info";
        }
    }

    private String getRiskBarClass(String risk) {
        switch (risk.toLowerCase()) {
            case "critical risk": return "severity-critical";
            case "high risk": return "severity-high";
            case "medium risk": return "severity-medium";
            case "low risk": return "severity-low";
            default: return "severity-info";
        }
    }

    private int getRiskPercentage(String risk) {
        switch (risk.toLowerCase()) {
            case "critical risk": return 100;
            case "high risk": return 75;
            case "medium risk": return 50;
            case "low risk": return 25;
            case "safe - no vulnerabilities": return 0;
            default: return 10;
        }
    }

    private String getRiskDescription(String risk) {
        switch (risk.toLowerCase()) {
            case "critical risk": return "The presence of exploitable Critical flaws demands immediate and prioritized development action to mitigate severe data loss risk.";
            case "high risk": return "The presence of exploitable Injection and Access Control flaws demands immediate and prioritized development action to mitigate severe data loss risk.";
            case "medium risk": return "Moderate security issues identified that should be addressed in the next development cycle.";
            case "low risk": return "Minor security improvements recommended for better security hygiene.";
            case "informational": return "Only informational findings identified with no security impact.";
            case "safe - no vulnerabilities": return "No security vulnerabilities found. Application security posture is excellent.";
            default: return "Overall security posture is acceptable with room for minor improvements.";
        }
    }

    private String generateHighRiskFindingsRows(List<VaptTestCase> allTestCases) {
        StringBuilder rows = new StringBuilder();
        // Show ALL test cases in the findings summary with their status (OPEN/CLOSED)
        for (VaptTestCase testCase : allTestCases) {
            String severity = testCase.getSeverity() != null ? testCase.getSeverity().toString() : testCase.getTestPlan().getSeverity().toString();
            String status = testCase.getVulnerabilityStatus() == VaptTestCase.VulnerabilityStatus.CLOSED ? "CLOSED" : "OPEN";
            String statusClass = testCase.getVulnerabilityStatus() == VaptTestCase.VulnerabilityStatus.CLOSED ?
                "text-green-600 font-bold" : "text-red-600 font-bold";

            rows.append("<tr class=\"border-b border-gray-300 hover:bg-gray-100 transition duration-150\">\n");
            String testCaseId = testCase.getTestPlan().getTestCaseId();
            String displayId = testCaseId.startsWith("TP-") ? testCaseId : "TP-" + testCaseId;
            rows.append("<td class=\"p-3 sm:p-4 font-mono blue-accent\">").append(displayId).append("</td>\n");
            rows.append("<td class=\"p-3 sm:p-4 font-semibold\">").append(testCase.getTestPlan().getVulnerabilityName()).append("</td>\n");
            rows.append("<td class=\"p-3 sm:p-4 text-center\"><span class=\"px-4 py-1 text-xs font-black rounded-full severity-").append(severity.toLowerCase()).append("\">").append(severity.toUpperCase()).append("</span></td>\n");
            rows.append("<td class=\"p-3 sm:p-4 text-center\"><span class=\"px-4 py-1 text-xs font-black rounded-full ").append(statusClass).append("\">").append(status).append("</span></td>\n");
            rows.append("</tr>\n");
        }

        if (allTestCases.isEmpty()) {
            rows.append("<tr><td colspan=\"4\" class=\"p-4 text-center text-gray-500\">No test cases found</td></tr>\n");
        }

        return rows.toString();
    }

    private String generateDetailedObservations(List<VaptTestCase> openTestCases) {
        StringBuilder observations = new StringBuilder();
        boolean isFirstCase = true;
        boolean isFirstSeverity = true;

        // Group test cases by severity
        Map<String, List<VaptTestCase>> severityGroups = new LinkedHashMap<>();
        severityGroups.put("CRITICAL", new ArrayList<>());
        severityGroups.put("HIGH", new ArrayList<>());
        severityGroups.put("MEDIUM", new ArrayList<>());
        severityGroups.put("LOW", new ArrayList<>());
        severityGroups.put("INFO", new ArrayList<>());

        for (VaptTestCase testCase : openTestCases) {
            String severity = testCase.getSeverity() != null ? testCase.getSeverity().toString() : testCase.getTestPlan().getSeverity().toString();
            severityGroups.get(severity).add(testCase);
        }

        // Process each severity group in order
        for (Map.Entry<String, List<VaptTestCase>> entry : severityGroups.entrySet()) {
            String severity = entry.getKey();
            List<VaptTestCase> testCases = entry.getValue();

            if (!testCases.isEmpty()) {
                // Add severity section header
                String severityPageBreak = isFirstSeverity ? "" : "page-break-before";
                String severityColor = getSeverityColorInline(severity);
                observations.append("<div class=\"mb-8 " + severityPageBreak + "\">\n");
                observations.append("<h2 class=\"text-2xl font-bold mb-6 pb-2 border-b-2 ").append(getSeverityBorderClass(severity)).append("\" style=\"color: ").append(severityColor).append(";\">\n");
                observations.append(severity).append(" Severity Findings\n");
                observations.append("</h2>\n");

                // Add test cases for this severity
                for (VaptTestCase testCase : testCases) {
                    String testCaseSeverity = testCase.getSeverity() != null ? testCase.getSeverity().toString() : testCase.getTestPlan().getSeverity().toString();
                    String severityClass = getSeverityClass(testCaseSeverity);
            String status = testCase.getVulnerabilityStatus() == VaptTestCase.VulnerabilityStatus.OPEN ? "OPEN" : "CLOSED";
            String pageBreakClass = isFirstCase ? "" : "page-break-before";

            String borderClass = getBorderHighlightClass(testCaseSeverity);
            observations.append("<div class=\"bg-gray-100 p-6 sm:p-10 rounded-xl detailed-observation " + borderClass + " " + pageBreakClass + "\">\n");
            observations.append("<div class=\"flex flex-col sm:flex-row justify-between items-start mb-6 pb-4 border-b border-gray-300\">\n");
            String testCaseId = testCase.getTestPlan().getTestCaseId();
            String displayId = testCaseId.startsWith("TP-") ? testCaseId : "TP-" + testCaseId;
            observations.append("<h3 class=\"text-2xl sm:text-3xl font-extrabold blue-accent mb-2 sm:mb-0\">").append(displayId).append(": ").append(testCase.getTestPlan().getVulnerabilityName()).append("</h3>\n");
            observations.append("<div class=\"flex flex-row items-center gap-2 mt-2 sm:mt-0\">\n");
            observations.append("<span class=\"px-4 py-1 text-sm font-black rounded-full ").append(severityClass).append(" shadow-lg\">").append(severity).append("</span>\n");
            String statusClass = testCase.getVulnerabilityStatus() == VaptTestCase.VulnerabilityStatus.CLOSED ?
                "status-closed" : "status-open";
            observations.append("<span class=\"").append(statusClass).append("\">").append(status).append("</span>\n");
            observations.append("</div>\n");
            observations.append("</div>\n");

            observations.append("<div class=\"space-y-6 text-gray-700\">\n");
            observations.append("<div>\n");
            observations.append("<h4 class=\"text-lg font-bold text-gray-800 mb-2 blue-accent\">Affected Asset & Description</h4>\n");
            observations.append("<p class=\"text-sm font-mono bg-gray-50 p-3 rounded mb-4 border border-gray-300\">\n");
            observations.append("<span class=\"blue-accent font-black\">ASSET:</span> ").append(testCase.getTestPlan().getVulnerabilityName()).append("\n");
            observations.append("</p>\n");
            observations.append("<p class=\"text-sm\">").append(testCase.getDescription() != null ? testCase.getDescription() : testCase.getTestPlan().getDescription()).append("</p>\n");
            observations.append("</div>\n");

            observations.append("<div>\n");
            observations.append("<h4 class=\"text-lg font-bold text-gray-800 mt-6 sm:mt-8 mb-2 blue-accent\">Test Procedure</h4>\n");
            String testProcedure = testCase.getTestProcedure() != null ? testCase.getTestProcedure() : testCase.getTestPlan().getTestProcedure();
            testProcedure = testProcedure.replace("\n", "<br>");
            observations.append("<p class=\"text-sm\">").append(testProcedure).append("</p>\n");
            observations.append("</div>\n");

            observations.append("<div>\n");
            observations.append("<h4 class=\"text-lg font-bold text-gray-800 mt-6 sm:mt-8 mb-2 blue-accent\">Impact</h4>\n");
            observations.append("<p class=\"text-sm\">").append(generateImpactDescription(testCase.getTestPlan().getSeverity())).append("</p>\n");
            observations.append("</div>\n");
            observations.append("</div>\n");

            observations.append("<div class=\"mt-8 pt-6 border-t border-gray-300\">\n");
            observations.append("<h4 class=\"text-lg font-bold text-gray-800 mb-4 blue-accent\">Proof of Concept</h4>\n");
            observations.append("<p class=\"text-sm italic text-gray-500 mb-4\">").append(testCase.getFindings() != null ? testCase.getFindings() : "Testing completed with findings documented.").append("</p>\n");

            // Add PoC images if they exist
            List<VaptPoc> pocs = getPocs(testCase.getId());
            if (!pocs.isEmpty()) {
                observations.append("<div class=\"mt-4 space-y-4\">\n");
                observations.append("<h5 class=\"text-sm font-semibold text-gray-700 mb-2\">Evidence Screenshots:</h5>\n");
                for (VaptPoc poc : pocs) {
                    if (poc.getFilePath() != null && !poc.getFilePath().trim().isEmpty()) {
                        try {
                            Path pocFilePath = Paths.get(poc.getFilePath());
                            if (Files.exists(pocFilePath) && Files.isReadable(pocFilePath)) {
                                String mimeType = getMimeType(poc.getFileName());
                                if (mimeType.startsWith("image/")) {
                                    // Read image file and encode as base64
                                    byte[] imageBytes = Files.readAllBytes(pocFilePath);
                                    String base64Image = Base64.getEncoder().encodeToString(imageBytes);
                                    String imageSrc = "data:" + mimeType + ";base64," + base64Image;

                                    observations.append("<div class=\"border border-gray-300 rounded-lg p-3 bg-gray-50\">\n");
                                    if (poc.getDescription() != null && !poc.getDescription().trim().isEmpty()) {
                                        observations.append("<p class=\"text-xs text-gray-600 mb-2 font-medium\">&#128221; ").append(poc.getDescription()).append("</p>\n");
                                    }
                                    observations.append("<img src=\"").append(imageSrc).append("\" alt=\"").append(poc.getFileName()).append("\" class=\"max-w-full h-auto rounded border border-gray-200 shadow-sm\" style=\"max-height: 400px; max-width: 100%;\">\n");
                                    observations.append("</div>\n");
                                } else {
                                    // For non-image files, just show filename
                                    observations.append("<div class=\"border border-gray-300 rounded-lg p-3 bg-gray-50\">\n");
                                    observations.append("<p class=\"text-xs text-gray-600\">&#128206; ").append(poc.getFileName());
                                    if (poc.getDescription() != null && !poc.getDescription().trim().isEmpty()) {
                                        observations.append(" - ").append(poc.getDescription());
                                    }
                                    observations.append("</p>\n");
                                    observations.append("</div>\n");
                                }
                            } else {
                                // File doesn't exist or isn't readable
                                observations.append("<div class=\"border border-red-300 rounded-lg p-3 bg-red-50\">\n");
                                observations.append("<p class=\"text-xs text-red-600\">&#9888; File not found: ").append(poc.getFileName());
                                if (poc.getDescription() != null && !poc.getDescription().trim().isEmpty()) {
                                    observations.append(" - ").append(poc.getDescription());
                                }
                                observations.append("</p>\n");
                                observations.append("<p class=\"text-xs text-gray-500\">Path: ").append(poc.getFilePath()).append("</p>\n");
                                observations.append("</div>\n");
                            }
                        } catch (Exception e) {
                            System.err.println("Error processing PoC file: " + poc.getFilePath() + " - " + e.getMessage());
                            // Show error in report
                            observations.append("<div class=\"border border-red-300 rounded-lg p-3 bg-red-50\">\n");
                            observations.append("<p class=\"text-xs text-red-600\">&#9888; Error loading file: ").append(poc.getFileName()).append("</p>\n");
                            observations.append("<p class=\"text-xs text-gray-500\">").append(e.getMessage()).append("</p>\n");
                            observations.append("</div>\n");
                        }
                    }
                }
                observations.append("</div>\n");
            }
observations.append("</div>\n");

// Add Remediation Blueprint and References after Evidence Screenshots
observations.append("<div class=\"mt-8 pt-6 border-t border-gray-300\">\n");
observations.append("<h4 class=\"text-lg font-bold text-gray-800 mb-2 blue-accent\">Remediation Blueprint</h4>\n");
observations.append("<ul class=\"list-disc list-inside space-y-3 text-sm ml-4\">\n");
observations.append("<li>").append(testCase.getTestPlan().getRemediation() != null ? testCase.getTestPlan().getRemediation() : "Implement proper security controls").append("</li>\n");
observations.append("</ul>\n");
observations.append("<h4 class=\"text-lg font-bold text-gray-800 mt-6 sm:mt-8 mb-2 blue-accent\">References</h4>\n");
observations.append("<div class=\"flex flex-wrap gap-2 text-xs font-semibold\">\n");
String vulnerabilityName = testCase.getTestPlan().getVulnerabilityName().toLowerCase();
List<String> references = getOfficialReferences(vulnerabilityName);
for (String ref : references) {
    observations.append("<span class=\"px-3 py-1 blue-bg-light rounded-full border border-blue-accent text-blue-800\">").append(ref).append("</span>\n");
}
observations.append("</div>\n");
observations.append("</div>\n");

observations.append("</div>\n");
isFirstCase = false;
        }

        // close severity section
        observations.append("</div>\n");
        isFirstSeverity = false;
    }
}

return observations.toString();
    }

    private String getSeverityClass(String severity) {
        switch (severity.toUpperCase()) {
            case "CRITICAL": return "severity-critical";
            case "HIGH": return "severity-high";
            case "MEDIUM": return "severity-medium";
            case "LOW": return "severity-low";
            case "INFO": return "severity-info";
            default: return "severity-info";
        }
    }

    private String getSeverityBorderClass(String severity) {
        switch (severity.toUpperCase()) {
            case "CRITICAL": return "border-red-500";
            case "HIGH": return "border-orange-500";
            case "MEDIUM": return "border-yellow-500";
            case "LOW": return "border-blue-500";
            case "INFO": return "border-gray-500";
            default: return "border-gray-500";
        }
    }

    private String getSeverityTextClass(String severity) {
        switch (severity.toUpperCase()) {
            case "CRITICAL": return "text-red-400";
            case "HIGH": return "text-orange-400";
            case "MEDIUM": return "text-yellow-400";
            case "LOW": return "text-blue-400";
            case "INFO": return "text-gray-400";
            default: return "text-gray-400";
        }
    }

    private String getSeverityColorInline(String severity) {
        switch (severity.toUpperCase()) {
            case "CRITICAL": return "#f87171"; // red-400
            case "HIGH": return "#fb923c"; // orange-400
            case "MEDIUM": return "#facc15"; // yellow-400
            case "LOW": return "#60a5fa"; // blue-400
            case "INFO": return "#9ca3af"; // gray-400
            default: return "#9ca3af"; // gray-400
        }
    }

    private String getBorderHighlightClass(String severity) {
        switch (severity.toUpperCase()) {
            case "CRITICAL": return "border-highlight-critical";
            case "HIGH": return "border-highlight-high";
            case "MEDIUM": return "border-highlight-medium";
            case "LOW": return "border-highlight-low";
            case "INFO": return "border-highlight-info";
            default: return "border-highlight-info";
        }
    }

    private List<String> getOfficialReferences(String vulnerabilityName) {
        List<String> references = new ArrayList<>();
        String name = vulnerabilityName.toLowerCase().trim();

        // OWASP Top 10 2021 mappings with official CWE references
        if (name.contains("sql injection") || name.contains("sqli")) {
            references.add("OWASP A03:2021 - Injection");
            references.add("CWE-89 - SQL Injection");
        } else if (name.contains("xss") || name.contains("cross-site scripting")) {
            references.add("OWASP A03:2021 - Injection");
            references.add("CWE-79 - Cross-site Scripting");
        } else if (name.contains("csrf") || name.contains("cross-site request forgery")) {
            references.add("OWASP A01:2021 - Broken Access Control");
            references.add("CWE-352 - Cross-Site Request Forgery");
        } else if (name.contains("broken access control") || name.contains("access control")) {
            references.add("OWASP A01:2021 - Broken Access Control");
            references.add("CWE-284 - Improper Access Control");
        } else if (name.contains("cryptographic") || name.contains("encryption") || name.contains("ssl") || name.contains("tls")) {
            references.add("OWASP A02:2021 - Cryptographic Failures");
            references.add("CWE-327 - Use of a Broken or Risky Cryptographic Algorithm");
        } else if (name.contains("insecure design") || name.contains("design flaw")) {
            references.add("OWASP A04:2021 - Insecure Design");
            references.add("CWE-710 - Improper Adherence to Coding Standards");
        } else if (name.contains("security misconfiguration") || name.contains("misconfiguration")) {
            references.add("OWASP A05:2021 - Security Misconfiguration");
            references.add("CWE-16 - Configuration");
        } else if (name.contains("vulnerable component") || name.contains("outdated component") || name.contains("dependency")) {
            references.add("OWASP A06:2021 - Vulnerable and Outdated Components");
            references.add("CWE-1104 - Use of Unmaintained Third Party Components");
        } else if (name.contains("identification") || name.contains("authentication") || name.contains("password") || name.contains("weak password")) {
            references.add("OWASP A07:2021 - Identification and Authentication Failures");
            references.add("CWE-287 - Improper Authentication");
        } else if (name.contains("integrity") || name.contains("data integrity") || name.contains("software integrity")) {
            references.add("OWASP A08:2021 - Software and Data Integrity Failures");
            references.add("CWE-345 - Insufficient Verification of Data Authenticity");
        } else if (name.contains("logging") || name.contains("monitoring") || name.contains("audit")) {
            references.add("OWASP A09:2021 - Security Logging and Monitoring Failures");
            references.add("CWE-778 - Insufficient Logging");
        } else if (name.contains("ssrf") || name.contains("server-side request forgery")) {
            references.add("OWASP A10:2021 - Server-Side Request Forgery");
            references.add("CWE-918 - Server-Side Request Forgery");
        } else if (name.contains("command injection") || name.contains("os command")) {
            references.add("OWASP A03:2021 - Injection");
            references.add("CWE-78 - OS Command Injection");
        } else if (name.contains("path traversal") || name.contains("directory traversal")) {
            references.add("OWASP A01:2021 - Broken Access Control");
            references.add("CWE-22 - Improper Limitation of a Pathname to a Restricted Directory");
        } else if (name.contains("xxe") || name.contains("xml external entity")) {
            references.add("OWASP A05:2021 - Security Misconfiguration");
            references.add("CWE-611 - Improper Restriction of XML External Entity Reference");
        } else if (name.contains("deserialization")) {
            references.add("OWASP A08:2021 - Software and Data Integrity Failures");
            references.add("CWE-502 - Deserialization of Untrusted Data");
        } else if (name.contains("session") || name.contains("session fixation")) {
            references.add("OWASP A07:2021 - Identification and Authentication Failures");
            references.add("CWE-384 - Session Fixation");
        } else if (name.contains("clickjacking") || name.contains("ui redress")) {
            references.add("OWASP A01:2021 - Broken Access Control");
            references.add("CWE-1021 - Improper Restriction of Rendered UI Layers or Frames");
        } else if (name.contains("idor") || name.contains("insecure direct object reference")) {
            references.add("OWASP A01:2021 - Broken Access Control");
            references.add("CWE-639 - Authorization Bypass Through User-Controlled Key");
        } else {
            // Default fallback for unmapped vulnerabilities
            references.add("OWASP A05:2021 - Security Misconfiguration");
            references.add("CWE-710 - Coding Standards");
        }

        return references;
    }

    public String generatePdfReport(Long reportId) throws IOException {
        VaptReport report = getVaptReportById(reportId)
                .orElseThrow(() -> new RuntimeException("VAPT report not found"));

        // Create reports directory if it doesn't exist (cross-platform)
        String reportsDir = System.getProperty("user.dir") + "/reports/";
        Path reportsPath = Paths.get(reportsDir);
        if (!Files.exists(reportsPath)) {
            Files.createDirectories(reportsPath);
        }

        String fileName = "vapt-report-" + reportId + ".pdf";
        String filePath = reportsDir + fileName;

        // Generate basic PDF using iText
        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            com.itextpdf.kernel.pdf.PdfWriter writer = new com.itextpdf.kernel.pdf.PdfWriter(fos);
            com.itextpdf.kernel.pdf.PdfDocument pdfDoc = new com.itextpdf.kernel.pdf.PdfDocument(writer);
            com.itextpdf.layout.Document document = new com.itextpdf.layout.Document(pdfDoc);
            document.setMargins(50, 50, 50, 50);

            document.add(new com.itextpdf.layout.element.Paragraph("DEFECTRIX - VAPT Report")
                    .setFontSize(20)
                    .setBold());
            document.add(new com.itextpdf.layout.element.Paragraph("Report ID: " + reportId));
            document.add(new com.itextpdf.layout.element.Paragraph("Client: " + report.getClient().getClientName()));
            document.add(new com.itextpdf.layout.element.Paragraph("Application: " + report.getApplication().getApplicationName()));
            document.add(new com.itextpdf.layout.element.Paragraph("Generated on: " + LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"))));
            document.close();
        } catch (Exception pdfException) {
            System.err.println("PDF generation failed: " + pdfException.getMessage());
            throw new IOException("PDF generation failed", pdfException);
        }

        // Verify file was created
        Path pdfPath = Paths.get(filePath);
        if (Files.exists(pdfPath)) {
            long fileSize = Files.size(pdfPath);
            if (fileSize == 0) {
                throw new IOException("Generated PDF file is empty");
            }
            System.out.println("PDF file generated successfully: " + filePath + " (size: " + fileSize + " bytes)");
        } else {
            throw new IOException("PDF file was not created");
        }

        return "/downloads/" + fileName;
    }




    private String getVersion() {
        return "1.0";
    }

    private String calculateOverallRisk(Map<String, Long> severityCounts) {
        long critical = severityCounts.getOrDefault("CRITICAL", 0L);
        long high = severityCounts.getOrDefault("HIGH", 0L);
        long medium = severityCounts.getOrDefault("MEDIUM", 0L);
        long low = severityCounts.getOrDefault("LOW", 0L);
        long info = severityCounts.getOrDefault("INFO", 0L);

        if (critical > 0) return "Critical Risk";
        if (high > 2) return "High Risk";
        if (high > 0 || medium > 3) return "Medium Risk";
        if (medium > 0 || low > 0) return "Low Risk";
        if (info > 0) return "Informational";
        return "Safe - No Vulnerabilities";
    }


    private String generateRiskDistributionChart(Map<String, Long> severityCounts) {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        severityCounts.forEach((severity, count) -> {
            if (count > 0) {
                dataset.setValue(severity, count);
            }
        });

        JFreeChart chart = ChartFactory.createPieChart(
            "Risk Distribution",
            dataset,
            true,
            true,
            false
        );

        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setBackgroundPaint(java.awt.Color.decode("#1a1a2e"));
        plot.setOutlinePaint(java.awt.Color.decode("#00d4ff"));

        return encodeChartToBase64(chart, 400, 300);
    }

    private String generateVulnerableAssetsChart(List<VaptTestCase> testCases) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        long passed = testCases.stream()
                .filter(tc -> tc.getStatus() == VaptTestCase.Status.PASSED)
                .count();
        long failed = testCases.stream()
                .filter(tc -> tc.getStatus() == VaptTestCase.Status.FAILED)
                .count();
        long notStarted = testCases.stream()
                .filter(tc -> tc.getStatus() == VaptTestCase.Status.NOT_STARTED)
                .count();

        dataset.addValue(passed, "Passed", "Test Cases");
        dataset.addValue(failed, "Failed", "Test Cases");
        dataset.addValue(notStarted, "Not Started", "Test Cases");

        JFreeChart chart = ChartFactory.createBarChart(
            "Test Case Status Distribution",
            "Status",
            "Count",
            dataset,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );

        chart.getPlot().setBackgroundPaint(java.awt.Color.decode("#1a1a2e"));
        chart.setBackgroundPaint(java.awt.Color.decode("#0a0a0a"));

        return encodeChartToBase64(chart, 400, 300);
    }

    private String generateTopApplicationsChart() {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        try {
            // Attempt DB-driven aggregation if repositories support it; otherwise fallback to mock
            // Group by application name from completed test cases
            Map<String, Long> counts = vaptTestCaseRepository.findAll().stream()
                .filter(tc -> tc.getStatus() == VaptTestCase.Status.PASSED)
                .collect(Collectors.groupingBy(tc -> tc.getVaptReport().getApplication().getApplicationName(), Collectors.counting()));
            counts.entrySet().stream()
                .filter(e -> e.getKey() != null)
                .sorted((a,b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(5)
                .forEach(e -> dataset.addValue(e.getValue(), "Vulnerabilities", e.getKey()));
            if (dataset.getColumnCount() == 0) {
                dataset.addValue(5, "Vulnerabilities", "App 1");
                dataset.addValue(3, "Vulnerabilities", "App 2");
                dataset.addValue(2, "Vulnerabilities", "App 3");
                dataset.addValue(1, "Vulnerabilities", "App 4");
                dataset.addValue(1, "Vulnerabilities", "App 5");
            }
        } catch (Exception ex) {
            dataset.addValue(5, "Vulnerabilities", "App 1");
            dataset.addValue(3, "Vulnerabilities", "App 2");
            dataset.addValue(2, "Vulnerabilities", "App 3");
            dataset.addValue(1, "Vulnerabilities", "App 4");
            dataset.addValue(1, "Vulnerabilities", "App 5");
        }

        JFreeChart chart = ChartFactory.createBarChart(
            "Top 5 Applications by Vulnerabilities",
            "Application",
            "Vulnerability Count",
            dataset,
            PlotOrientation.HORIZONTAL,
            true,
            true,
            false
        );

        chart.getPlot().setBackgroundPaint(java.awt.Color.decode("#1a1a2e"));
        chart.setBackgroundPaint(java.awt.Color.decode("#0a0a0a"));

        return encodeChartToBase64(chart, 400, 300);
    }

    private long calculateTestingDays(LocalDateTime startDate) {
        if (startDate == null) return 1;
        return java.time.temporal.ChronoUnit.DAYS.between(startDate.toLocalDate(), LocalDate.now()) + 1;
    }

    private String generateImpactDescription(TestPlan.Severity severity) {
        switch (severity) {
            case CRITICAL:
                return "Business compromise, data breach, full access with high financial & reputational loss";
            case HIGH:
                return "Unauthorized access, sensitive data exposure with major compliance violation";
            case MEDIUM:
                return "Partial compromise, data leakage, operational disruption";
            case LOW:
                return "Minor misconfiguration or info disclosure with negligible impact";
            case INFO:
                return "Informational findings with no security impact";
            default:
                return "Impact assessment pending";
        }
    }

    private String encodeChartToBase64(JFreeChart chart, int width, int height) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ChartUtils.writeChartAsPNG(baos, chart, width, height);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            System.err.println("Error encoding chart to base64: " + e.getMessage());
            return "";
        }
    }

    private String getStatusDisplay(VaptTestCase.Status status) {
        if (status == null) return "Open";
        switch (status) {
            case NOT_STARTED:
                return "Open";
            case IN_PROGRESS:
                return "In Progress";
            case PASSED:
                return "Closed";
            case FAILED:
                return "Open";  // Changed from "Failed" to "Open" for OPEN vulnerability status
            case NOT_APPLICABLE:
                return "Not Applicable";
            default:
                return status.toString();
        }
    }

    private String getStatusClass(VaptTestCase.Status status) {
        if (status == null) return "text-gray-400";
        switch (status) {
            case NOT_STARTED:
                return "text-gray-400";
            case IN_PROGRESS:
                return "text-yellow-400";
            case PASSED:
                return "text-green-400";
            case FAILED:
                return "text-red-400";
            default:
                return "text-gray-400";
        }
    }

    private String getMimeType(String fileName) {
        if (fileName == null) return "image/png";
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        switch (ext) {
            case "png": return "image/png";
            case "jpg":
            case "jpeg": return "image/jpeg";
            case "gif": return "image/gif";
            case "bmp": return "image/bmp";
            default: return "image/png";
        }
    }

    private int getPictureType(String mimeType) {
        switch (mimeType) {
            case "image/png": return XWPFDocument.PICTURE_TYPE_PNG;
            case "image/jpeg":
            case "image/jpg": return XWPFDocument.PICTURE_TYPE_JPEG;
            case "image/gif": return XWPFDocument.PICTURE_TYPE_GIF;
            case "image/bmp": return XWPFDocument.PICTURE_TYPE_BMP;
            default: return XWPFDocument.PICTURE_TYPE_PNG;
        }
    }

    @Transactional
    public VaptReport updateReportConfig(Long reportId, Map<String, Object> config) {
        VaptReport report = getVaptReportById(reportId)
                .orElseThrow(() -> new RuntimeException("VAPT report not found"));

        // Assessment date is automatically set on report creation and cannot be changed
        // Set expiry date if not already set
        if (report.getExpiryDate() == null && report.getAssessmentDate() != null) {
            report.setExpiryDate(report.getAssessmentDate().plusMonths(6));
        }

        if (config.get("reportVersion") != null) {
            report.setReportVersion(((String) config.get("reportVersion")).trim());
        }
        if (config.get("preparedBy") != null) {
            report.setPreparedBy(((String) config.get("preparedBy")).trim());
        }
        if (config.get("reviewedBy") != null) {
            report.setReviewedBy(((String) config.get("reviewedBy")).trim());
        }
        if (config.get("submittedTo") != null) {
            report.setSubmittedTo(((String) config.get("submittedTo")).trim());
        }
        if (config.get("objective") != null) {
            report.setObjective(((String) config.get("objective")).trim());
        }
        if (config.get("scope") != null) {
            report.setScope(((String) config.get("scope")).trim());
        }
        if (config.get("approach") != null) {
            report.setApproach(((String) config.get("approach")).trim());
        }
        if (config.get("keyHighlights") != null) {
            report.setKeyHighlights(((String) config.get("keyHighlights")).trim());
        }
        if (config.get("assetType") != null) {
            report.setAssetType(((String) config.get("assetType")).trim());
        }
        if (config.get("urls") != null) {
            report.setUrls(((String) config.get("urls")).trim());
        }

        try {
            if (config.get("startDate") != null && !((String) config.get("startDate")).trim().isEmpty()) {
                report.setStartDate(LocalDate.parse((String) config.get("startDate")));
            }
        } catch (Exception e) {
            System.err.println("Error parsing startDate: " + config.get("startDate"));
        }

        try {
            if (config.get("endDate") != null && !((String) config.get("endDate")).trim().isEmpty()) {
                report.setEndDate(LocalDate.parse((String) config.get("endDate")));
            }
        } catch (Exception e) {
            System.err.println("Error parsing endDate: " + config.get("endDate"));
        }

        if (config.get("testers") != null) {
            report.setTesters(((String) config.get("testers")).trim());
        }
        if (config.get("recommendations") != null) {
            report.setRecommendations(((String) config.get("recommendations")).trim());
        }
        if (config.get("nextSteps") != null) {
            report.setNextSteps(((String) config.get("nextSteps")).trim());
        }
        if (config.get("approvedBy") != null) {
            report.setApprovedBy(((String) config.get("approvedBy")).trim());
        }

        // Handle signature fields - store in existing fields or extend config
        // For now, store signature paths in a way that can be retrieved
        // Note: This is a workaround since entity doesn't have signature fields

        return vaptReportRepository.save(report);
    }

    @Transactional
    public void updateReportCounts(Long reportId) {
        VaptReport report = getVaptReportById(reportId)
                .orElseThrow(() -> new RuntimeException("VAPT report not found"));

        List<VaptTestCase> testCases = getVaptTestCases(reportId);
        // Only count test cases with OPEN vulnerability status for summary
        Map<String, Long> severityCounts = testCases.stream()
                .filter(tc -> tc.getVulnerabilityStatus() == VaptTestCase.VulnerabilityStatus.OPEN)
                .collect(Collectors.groupingBy(
                        tc -> tc.getSeverity() != null ? tc.getSeverity().toString() : tc.getTestPlan().getSeverity().toString(),
                        Collectors.counting()
                ));

        report.setCriticalCount(severityCounts.getOrDefault("CRITICAL", 0L));
        report.setHighCount(severityCounts.getOrDefault("HIGH", 0L));
        report.setMediumCount(severityCounts.getOrDefault("MEDIUM", 0L));
        report.setLowCount(severityCounts.getOrDefault("LOW", 0L));
        report.setInfoCount(severityCounts.getOrDefault("INFO", 0L));

        String overallRisk = calculateOverallRisk(severityCounts);
        report.setOverallRisk(overallRisk);
        report.setPostureLevel(overallRisk);

        // Update end date and total days only if not already set
        if (report.getEndDate() == null) {
            report.setEndDate(LocalDate.now());
        }
        if (report.getTotalDays() == null) {
            if (report.getStartDate() != null && report.getEndDate() != null) {
                // Calculate total days between start and end date (inclusive)
                report.setTotalDays(java.time.temporal.ChronoUnit.DAYS.between(report.getStartDate(), report.getEndDate()) + 1);
            } else if (report.getStartDate() != null) {
                // Fallback to start date and current date if end date is not set
                report.setTotalDays(java.time.temporal.ChronoUnit.DAYS.between(report.getStartDate(), LocalDate.now()) + 1);
            }
        }

        try {
            vaptReportRepository.save(report);
            // Force flush to ensure immediate database consistency
            vaptReportRepository.flush();
        } catch (Exception e) {
            System.err.println("Error updating report counts for report ID " + reportId + ": " + e.getMessage());
            e.printStackTrace();
            // Don't throw exception here - log and continue to prevent 500 errors
            // The report generation should still work even if count update fails
        }
    }

    public boolean isReportExpired(VaptReport report) {
        if (report.getExpiryDate() == null) {
            return false; // Not expired if no expiry date set
        }
        return LocalDate.now().isAfter(report.getExpiryDate());
    }

    public boolean isReportExpired(Long reportId) {
        VaptReport report = getVaptReportById(reportId)
                .orElseThrow(() -> new RuntimeException("VAPT report not found"));
        return isReportExpired(report);
    }

    private String getSignatureImageData(Long reportId, String signatureType) {
        try {
            // Look for signature file
            String signaturesDir = System.getProperty("user.dir") + "/uploads/signatures/";
            Path signaturesPath = Paths.get(signaturesDir);

            if (!Files.exists(signaturesPath)) {
                return ""; // No signatures directory
            }

            // Find the most recent signature file for this report and type
            String filePrefix = "signature_" + reportId + "_" + signatureType + "_";
            Path signatureFile = Files.list(signaturesPath)
                    .filter(path -> path.getFileName().toString().startsWith(filePrefix))
                    .sorted((a, b) -> Long.compare(b.toFile().lastModified(), a.toFile().lastModified()))
                    .findFirst()
                    .orElse(null);

            if (signatureFile != null && Files.exists(signatureFile)) {
                // Read file and convert to base64 data URL
                byte[] fileBytes = Files.readAllBytes(signatureFile);
                String mimeType = getMimeType(signatureFile.getFileName().toString());
                String base64Data = Base64.getEncoder().encodeToString(fileBytes);
                return "data:" + mimeType + ";base64," + base64Data;
            }
        } catch (Exception e) {
            System.err.println("Error loading signature for report " + reportId + ", type " + signatureType + ": " + e.getMessage());
        }

        return ""; // Return empty string if no signature found
    }

    public List<TestPlan> getTestPlansForReport(Long reportId) {
        // Return all test plans (since the frontend will filter based on selections)
        return testPlanRepository.findAll();
    }

    @Transactional
    public void deleteVaptReport(Long reportId) {
        VaptReport report = getVaptReportById(reportId)
                .orElseThrow(() -> new RuntimeException("VAPT report not found"));

        // Delete all associated test cases and their POCs
        List<VaptTestCase> testCases = getVaptTestCases(reportId);
        for (VaptTestCase testCase : testCases) {
            // Delete POCs for this test case
            List<VaptPoc> pocs = getPocs(testCase.getId());
            for (VaptPoc poc : pocs) {
                deletePoc(poc.getId(), null); // Pass null for currentUser since no user tracking
            }
            // Delete the test case
            vaptTestCaseRepository.delete(testCase);
        }

        // Delete the report
        vaptReportRepository.delete(report);
    }

}

