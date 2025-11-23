package com.defecttracker.service;

import com.defecttracker.entity.VaptTestCase;
import com.defecttracker.entity.TestPlan;
import com.defecttracker.entity.Client;
import com.defecttracker.entity.VaptReport;
import com.defecttracker.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {


    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private TestPlanRepository testPlanRepository;

    @Autowired
    private DefectRepository defectRepository;

    @Autowired
    private VaptTestCaseRepository vaptTestCaseRepository;

    @Autowired
    private VaptReportRepository vaptReportRepository;

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalUsers", 1); // Only admin user
        stats.put("totalClients", clientRepository.countTotalClients());
        stats.put("totalApplications", applicationRepository.countTotalApplications());
        stats.put("totalTestPlans", testPlanRepository.countTotalTestPlans());
        stats.put("totalDefects", defectRepository.countTotalDefects());
        stats.put("openDefects", defectRepository.countOpenDefects());
        stats.put("closedDefects", defectRepository.countClosedDefects());

        // VAPT Test Case vulnerability status counts
        stats.put("openVulnerabilities", vaptTestCaseRepository.countByVulnerabilityStatus(VaptTestCase.VulnerabilityStatus.OPEN));
        stats.put("closedVulnerabilities", vaptTestCaseRepository.countByVulnerabilityStatus(VaptTestCase.VulnerabilityStatus.CLOSED));

        // VAPT test cases by severity (using TestPlan.Severity)
        Map<String, Long> defectsBySeverity = new HashMap<>();
        for (TestPlan.Severity severity : TestPlan.Severity.values()) {
            defectsBySeverity.put(severity.name(), vaptTestCaseRepository.countBySeverity(severity));
        }
        stats.put("defectsBySeverity", defectsBySeverity);


        return stats;
    }

    public Map<String, Object> getDefectsByApplication() {
        List<Object[]> results = defectRepository.findAll().stream()
            .collect(Collectors.groupingBy(
                defect -> defect.getApplication().getApplicationName(),
                Collectors.counting()
            ))
            .entrySet().stream()
            .map(entry -> new Object[]{entry.getKey(), entry.getValue()})
            .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("data", results);
        return response;
    }

    public Map<String, Object> getMonthlyTrends() {
        // Get VAPT test cases from last 6 months
        LocalDateTime sixMonthsAgo = LocalDateTime.now().minusMonths(6);
        List<VaptTestCase> recentVaptCases = vaptTestCaseRepository.findByCreatedAtBetween(sixMonthsAgo, LocalDateTime.now());

        // Group by month and status
        Map<String, Map<String, Long>> monthlyData = recentVaptCases.stream()
            .collect(Collectors.groupingBy(
                vaptCase -> vaptCase.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM")),
                Collectors.groupingBy(
                    vaptCase -> vaptCase.getVulnerabilityStatus().name(),
                    Collectors.counting()
                )
            ));

        List<Map<String, Object>> data = monthlyData.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> {
                Map<String, Object> map = new HashMap<>();
                map.put("month", entry.getKey());
                Map<String, Long> statusCounts = entry.getValue();
                map.put("count", statusCounts.getOrDefault("OPEN", 0L) + statusCounts.getOrDefault("CLOSED", 0L));
                return map;
            })
            .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("data", data);
        return response;
    }

    public Map<String, Object> getClientsWithMostDefects() {
        List<Object[]> results = clientRepository.findAll().stream()
            .map(client -> {
                long defectCount = defectRepository.countByApplication(client.getId());
                return new Object[]{client.getClientName(), defectCount};
            })
            .sorted((a, b) -> Long.compare((Long) b[1], (Long) a[1]))
            .limit(10)
            .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("data", results);
        return response;
    }

    public Map<String, Object> getProjectsTracking() {
        List<Client> clients = clientRepository.findAll();
        List<Map<String, Object>> trackingData = new ArrayList<>();

        for (Client client : clients) {
            Map<String, Object> clientData = new HashMap<>();
            clientData.put("clientName", client.getClientName());
            clientData.put("manager", client.getManager() != null ? client.getManager() : "N/A");

            // Total Applications
            long totalApplications = client.getApplications().size();
            clientData.put("totalApplications", totalApplications);

            // Get VAPT reports for this client
            List<VaptReport> reports = vaptReportRepository.findAll().stream()
                .filter(report -> report.getClient().getId().equals(client.getId()))
                .collect(Collectors.toList());

            // Tested Applications (applications with reports)
            long testedApplications = reports.stream()
                .map(VaptReport::getApplication)
                .distinct()
                .count();
            clientData.put("testedApplications", testedApplications);

            // Pending For Testing
            clientData.put("pendingForTesting", totalApplications - testedApplications);

            // Aggregate severity counts from all reports
            long critical = reports.stream().mapToLong(r -> r.getCriticalCount() != null ? r.getCriticalCount() : 0).sum();
            long high = reports.stream().mapToLong(r -> r.getHighCount() != null ? r.getHighCount() : 0).sum();
            long medium = reports.stream().mapToLong(r -> r.getMediumCount() != null ? r.getMediumCount() : 0).sum();
            long low = reports.stream().mapToLong(r -> r.getLowCount() != null ? r.getLowCount() : 0).sum();
            long info = reports.stream().mapToLong(r -> r.getInfoCount() != null ? r.getInfoCount() : 0).sum();

            clientData.put("critical", critical);
            clientData.put("high", high);
            clientData.put("medium", medium);
            clientData.put("low", low);
            clientData.put("info", info);
            clientData.put("totalVulnerabilitiesCount", critical + high + medium + low + info);

            // Dates
            if (!reports.isEmpty()) {
                // Reported Date: earliest report createdAt
                LocalDateTime earliestReport = reports.stream()
                    .map(VaptReport::getCreatedAt)
                    .min(LocalDateTime::compareTo)
                    .orElse(null);
                clientData.put("reportedDate", earliestReport);

                // Last Tested Date: latest endDate or updatedAt
                LocalDateTime latestTest = reports.stream()
                    .map(r -> r.getEndDate() != null ? r.getEndDate().atStartOfDay() : r.getUpdatedAt())
                    .max(LocalDateTime::compareTo)
                    .orElse(null);
                clientData.put("lastTestedDate", latestTest);

                // Expire Date: latest endDate (for now)
                LocalDate latestEndDate = reports.stream()
                    .filter(r -> r.getEndDate() != null)
                    .map(VaptReport::getEndDate)
                    .max(LocalDate::compareTo)
                    .orElse(null);
                clientData.put("expireDate", latestEndDate);
            } else {
                clientData.put("reportedDate", null);
                clientData.put("lastTestedDate", null);
                clientData.put("expireDate", null);
            }

            trackingData.add(clientData);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("data", trackingData);
        return response;
    }
}
