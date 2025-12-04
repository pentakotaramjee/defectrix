package com.defecttracker.repository;

import com.defecttracker.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByIsReadFalseOrderByCreatedAtDesc();

    List<Notification> findByVaptReportIdAndIsReadFalseOrderByCreatedAtDesc(Long vaptReportId);

    @Query("SELECT n FROM Notification n WHERE n.vaptReport.id = :reportId AND n.type = :type AND n.createdAt > :since")
    List<Notification> findByVaptReportIdAndTypeAndCreatedAfter(
        @Param("reportId") Long reportId,
        @Param("type") Notification.NotificationType type,
        @Param("since") LocalDateTime since
    );

    @Query("SELECT COUNT(n) FROM Notification n WHERE n.isRead = false")
    long countByIsReadFalse();

    @Query("SELECT n FROM Notification n WHERE n.vaptReport.id = :reportId AND n.daysUntilExpiry = :days AND n.type = 'REPORT_EXPIRY_WARNING'")
    List<Notification> findByVaptReportIdAndDaysUntilExpiryAndType(
        @Param("reportId") Long reportId,
        @Param("days") Integer days
    );

    @Query("SELECT n FROM Notification n WHERE n.vaptReport.id = :reportId AND n.type = :type AND DATE(n.createdAt) = :date")
    List<Notification> findByVaptReportIdAndTypeAndCreatedAtDate(
        @Param("reportId") Long reportId,
        @Param("type") Notification.NotificationType type,
        @Param("date") java.time.LocalDate date
    );
}