package com.defecttracker.controller;

import com.defecttracker.entity.Defect;
import com.defecttracker.entity.DefectHistory;
import com.defecttracker.service.DefectService;
import com.defecttracker.service.VaptReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/defects")
@CrossOrigin(origins = "*")
public class DefectController {

    @Autowired
    private DefectService defectService;

    @Autowired
    private VaptReportService vaptReportService;

    @PostMapping
    public ResponseEntity<Defect> createDefect(@RequestBody Defect defect) {
        Defect createdDefect = defectService.createDefect(defect);
        return ResponseEntity.ok(createdDefect);
    }

    @PostMapping("/upload")
    public ResponseEntity<Defect> createDefectWithFile(
            @RequestParam("clientId") Long clientId,
            @RequestParam("applicationId") Long applicationId,
            @RequestParam("testPlanId") Long testPlanId,
            @RequestParam("severity") String severity,
            @RequestParam("description") String description,
            @RequestParam(value = "testingProcedure", required = false) String testingProcedure,
            @RequestParam(value = "testedBy", required = false) String testedBy,
            @RequestParam(value = "manager", required = false) String manager,
            @RequestParam(value = "status", defaultValue = "NEW") String status,
            @RequestParam(value = "pocFile", required = false) MultipartFile pocFile) {

        Defect defect = new Defect();
        defect.setClient(new com.defecttracker.entity.Client());
        defect.getClient().setId(clientId);
        defect.setApplication(new com.defecttracker.entity.Application());
        defect.getApplication().setId(applicationId);
        defect.setTestPlan(new com.defecttracker.entity.TestPlan());
        defect.getTestPlan().setId(testPlanId);
        defect.setSeverity(Defect.Severity.valueOf(severity));
        defect.setDescription(description);
        defect.setTestingProcedure(testingProcedure);
        defect.setTestedBy(testedBy);
        defect.setManager(manager);
        defect.setStatus(Defect.Status.valueOf(status));

        // Set closed date if status is CLOSED
        if (Defect.Status.valueOf(status) == Defect.Status.CLOSED) {
            defect.setClosedDate(java.time.LocalDateTime.now());
        }

        Defect createdDefect = defectService.createDefectWithFile(defect, pocFile);
        return ResponseEntity.ok(createdDefect);
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllDefects() {
        // Instead of returning Defect entities, return VAPT vulnerabilities as defects
        List<Map<String, Object>> vulnerabilities = new java.util.ArrayList<>();

        try {
            // Get all VAPT reports with client and application fetched
            List<com.defecttracker.entity.VaptReport> reports = vaptReportService.getVaptReportRepository()
                .findAllWithClientAndApplication();

            for (com.defecttracker.entity.VaptReport report : reports) {
                List<com.defecttracker.entity.VaptTestCase> testCases = vaptReportService.getVaptTestCases(report.getId());
                for (com.defecttracker.entity.VaptTestCase testCase : testCases) {
                    // Return ALL test cases, not just FAILED ones
                    Map<String, Object> vulnData = new java.util.HashMap<>();
                    vulnData.put("id", testCase.getId());
                    vulnData.put("defectId", "VULN-" + testCase.getId());
                    vulnData.put("description", testCase.getFindings() != null ? testCase.getFindings() : testCase.getDescription());
                    vulnData.put("severity", testCase.getTestPlan().getSeverity().toString());
                    vulnData.put("status", testCase.getVulnerabilityStatus().toString());
                    vulnData.put("client", testCase.getVaptReport().getClient());
                    vulnData.put("application", testCase.getVaptReport().getApplication());
                    vulnData.put("testPlan", testCase.getTestPlan());
                    vulnData.put("createdAt", testCase.getCreatedAt());
                    vulnData.put("updatedAt", testCase.getUpdatedAt());

                    // Add new fields from client and vapt report data
                    vulnData.put("testedBy", report.getTesters());
                    vulnData.put("closedDate", testCase.getVulnerabilityStatus() == com.defecttracker.entity.VaptTestCase.VulnerabilityStatus.CLOSED ? testCase.getUpdatedAt() : null);
                    vulnData.put("manager", report.getClient().getManager());

                    vulnerabilities.add(vulnData);
                }
            }
        } catch (Exception e) {
            System.err.println("Error getting vulnerabilities: " + e.getMessage());
            // Return empty list if there's an error
        }

        return ResponseEntity.ok(vulnerabilities);
    }

    @GetMapping("/paged")
    public ResponseEntity<Page<Defect>> getDefects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Defect> defects = defectService.getDefects(pageable);
        return ResponseEntity.ok(defects);
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<Defect>> getDefectsByClient(@PathVariable Long clientId) {
        List<Defect> defects = defectService.getDefectsByClient(clientId);
        return ResponseEntity.ok(defects);
    }

    @GetMapping("/client/{clientId}/search")
    public ResponseEntity<Page<Defect>> searchDefectsByClient(
            @PathVariable Long clientId,
            @RequestParam String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Defect> defects = defectService.searchDefectsByClient(clientId, search, pageable);
        return ResponseEntity.ok(defects);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Defect> getDefectById(@PathVariable Long id) {
        return defectService.getDefectById(id)
                .map(defect -> ResponseEntity.ok(defect))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/defect-id/{defectId}")
    public ResponseEntity<Defect> getDefectByDefectId(@PathVariable String defectId) {
        return defectService.getDefectByDefectId(defectId)
                .map(defect -> ResponseEntity.ok(defect))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Defect> updateDefect(@PathVariable Long id, @RequestBody Defect defect) {
        try {
            Defect updatedDefect = defectService.updateDefect(id, defect);
            return ResponseEntity.ok(updatedDefect);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDefect(@PathVariable Long id) {
        defectService.deleteDefect(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<DefectHistory>> getDefectHistory(@PathVariable Long id) {
        List<DefectHistory> history = defectService.getDefectHistory(id);
        return ResponseEntity.ok(history);
    }
}
