package com.defecttracker.service;

import com.defecttracker.entity.Notification;
import com.defecttracker.entity.VaptReport;
import com.defecttracker.repository.NotificationRepository;
import com.defecttracker.repository.VaptReportRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private VaptReportRepository vaptReportRepository;

    /**
     * Scheduled task to check for report expiry notifications
     * Runs every day at midnight
     */
    @Scheduled(cron = "0 0 0 * * ?") // Every day at midnight
    @Transactional
    public void checkReportExpiryNotifications() {
        System.out.println("Checking for report expiry notifications...");

        List<VaptReport> allReports = vaptReportRepository.findAll();

        for (VaptReport report : allReports) {
            if (report.getAssessmentDate() != null) {
                checkAndCreateExpiryNotification(report);
            }
        }

        System.out.println("Report expiry notification check completed.");
    }

    /**
     * Check and create expiry notification for a specific report
     */
    @Transactional
    public void checkAndCreateExpiryNotification(VaptReport report) {
        LocalDate expiryDate = report.getExpiryDate() != null ? report.getExpiryDate() :
            (report.getAssessmentDate() != null ? report.getAssessmentDate().plusMonths(6) : null);
        if (expiryDate == null) {
            return;
        }

        LocalDate today = LocalDate.now();
        long daysUntilExpiry = ChronoUnit.DAYS.between(today, expiryDate);

        // Send daily notifications for reports expiring within 10 days
        if (daysUntilExpiry <= 10 && daysUntilExpiry >= 0) {
            // Check if notification already sent today
            List<Notification> todayNotifications = notificationRepository
                .findByVaptReportIdAndTypeAndCreatedAtDate(report.getId(), Notification.NotificationType.REPORT_EXPIRY_WARNING, today);

            if (todayNotifications.isEmpty()) {
                createExpiryWarningNotification(report, (int) daysUntilExpiry);
            }
        }

        // Check if report has expired and create expired notification
        if (daysUntilExpiry < 0 && !isExpiredNotificationExists(report)) {
            createExpiredNotification(report);
        }
    }

    /**
     * Create expiry warning notification
     */
    private void createExpiryWarningNotification(VaptReport report, int daysUntilExpiry) {
        String title = "VAPT Report Expiring Soon";
        String message = String.format(
            "The VAPT report for %s - %s will expire in %d day%s. Please initiate a new assessment.",
            report.getClient().getClientName(),
            report.getApplication().getApplicationName(),
            daysUntilExpiry,
            daysUntilExpiry == 1 ? "" : "s"
        );

        Notification notification = new Notification();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(Notification.NotificationType.REPORT_EXPIRY_WARNING);
        notification.setPriority(getPriorityForDays(daysUntilExpiry));
        notification.setIsRead(false);
        notification.setVaptReport(report);
        notification.setDaysUntilExpiry(daysUntilExpiry);

        notificationRepository.save(notification);
        System.out.println("Created expiry warning notification for report ID: " + report.getId());
    }

    /**
     * Create expired notification
     */
    private void createExpiredNotification(VaptReport report) {
        String title = "VAPT Report Has Expired";
        String message = String.format(
            "The VAPT report for %s - %s has expired. Please create a new assessment to maintain security compliance.",
            report.getClient().getClientName(),
            report.getApplication().getApplicationName()
        );

        Notification notification = new Notification();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(Notification.NotificationType.REPORT_EXPIRED);
        notification.setPriority(Notification.Priority.CRITICAL);
        notification.setIsRead(false);
        notification.setVaptReport(report);
        notification.setDaysUntilExpiry(0);

        notificationRepository.save(notification);
        System.out.println("Created expired notification for report ID: " + report.getId());
    }

    /**
     * Check if expired notification already exists for the report
     */
    private boolean isExpiredNotificationExists(VaptReport report) {
        List<Notification> expiredNotifications = notificationRepository
            .findByVaptReportIdAndTypeAndCreatedAfter(
                report.getId(),
                Notification.NotificationType.REPORT_EXPIRED,
                LocalDateTime.now().minusDays(1) // Check for notifications created in the last day
            );
        return !expiredNotifications.isEmpty();
    }

    /**
     * Get priority based on days until expiry
     */
    private Notification.Priority getPriorityForDays(int daysUntilExpiry) {
        if (daysUntilExpiry <= 1) {
            return Notification.Priority.CRITICAL;
        } else if (daysUntilExpiry <= 3) {
            return Notification.Priority.HIGH;
        } else if (daysUntilExpiry <= 5) {
            return Notification.Priority.MEDIUM;
        } else {
            return Notification.Priority.LOW;
        }
    }

    /**
     * Get all unread notifications
     */
    public List<Notification> getUnreadNotifications() {
        return notificationRepository.findByIsReadFalseOrderByCreatedAtDesc();
    }

    /**
     * Get unread notifications for a specific report
     */
    public List<Notification> getUnreadNotificationsForReport(Long reportId) {
        return notificationRepository.findByVaptReportIdAndIsReadFalseOrderByCreatedAtDesc(reportId);
    }

    /**
     * Mark notification as read
     */
    @Transactional
    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new RuntimeException("Notification not found"));
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    /**
     * Mark all notifications as read
     */
    @Transactional
    public void markAllAsRead() {
        List<Notification> unreadNotifications = notificationRepository.findByIsReadFalseOrderByCreatedAtDesc();
        for (Notification notification : unreadNotifications) {
            notification.setIsRead(true);
        }
        notificationRepository.saveAll(unreadNotifications);
    }

    /**
     * Get notification count
     */
    public long getUnreadNotificationCount() {
        return notificationRepository.countByIsReadFalse();
    }

    /**
     * Manual trigger for checking notifications (for testing)
     */
    public void triggerNotificationCheck() {
        checkReportExpiryNotifications();
    }
}