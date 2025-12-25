package com.environmental.monitoring.repository;

import com.environmental.monitoring.model.Alert;
import com.environmental.monitoring.model.AlertSeverity;
import com.environmental.monitoring.model.AlertStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {

    // Find alerts by sensor
    Page<Alert> findBySensorId(Long sensorId, Pageable pageable);

    List<Alert> findBySensorIdAndStatus(Long sensorId, AlertStatus status);

    // Find alerts by status
    Page<Alert> findByStatus(AlertStatus status, Pageable pageable);

    List<Alert> findByStatusIn(List<AlertStatus> statuses);

    // Find alerts by severity
    Page<Alert> findBySeverity(AlertSeverity severity, Pageable pageable);

    Page<Alert> findBySeverityIn(List<AlertSeverity> severities, Pageable pageable);

    // Find active alerts
    @Query("SELECT a FROM Alert a WHERE a.status = 'ACTIVE' ORDER BY a.triggeredAt DESC")
    List<Alert> findActiveAlerts();

    @Query("SELECT a FROM Alert a WHERE a.status = 'ACTIVE' AND a.severity = :severity ORDER BY a.triggeredAt DESC")
    List<Alert> findActiveAlertsBySeverity(@Param("severity") AlertSeverity severity);

    // Count alerts
    long countByStatus(AlertStatus status);

    long countBySeverity(AlertSeverity severity);

    long countByStatusAndSeverity(AlertStatus status, AlertSeverity severity);

    @Query("SELECT COUNT(a) FROM Alert a WHERE a.status = 'ACTIVE'")
    long countActiveAlerts();

    // Find alerts in time range
    @Query("SELECT a FROM Alert a WHERE a.triggeredAt BETWEEN :start AND :end ORDER BY a.triggeredAt DESC")
    Page<Alert> findByTriggeredAtBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            Pageable pageable);

    // Find alerts by sensor and time range
    @Query("SELECT a FROM Alert a WHERE a.sensor.id = :sensorId AND a.triggeredAt BETWEEN :start AND :end ORDER BY a.triggeredAt DESC")
    Page<Alert> findBySensorIdAndTriggeredAtBetween(
            @Param("sensorId") Long sensorId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            Pageable pageable);

    // Find unacknowledged alerts
    @Query("SELECT a FROM Alert a WHERE a.status = 'ACTIVE' AND a.acknowledgedAt IS NULL ORDER BY a.severity DESC, a.triggeredAt DESC")
    List<Alert> findUnacknowledgedAlerts();

    // Find alerts by alert rule
    Page<Alert> findByAlertRuleId(Long alertRuleId, Pageable pageable);

    // Find recent alerts for a sensor
    @Query("SELECT a FROM Alert a WHERE a.sensor.id = :sensorId ORDER BY a.triggeredAt DESC")
    List<Alert> findRecentBySensorId(@Param("sensorId") Long sensorId, Pageable pageable);

    // Complex search
    @Query("SELECT a FROM Alert a WHERE " +
            "(:sensorId IS NULL OR a.sensor.id = :sensorId) AND " +
            "(:status IS NULL OR a.status = :status) AND " +
            "(:severity IS NULL OR a.severity = :severity) AND " +
            "(:startTime IS NULL OR a.triggeredAt >= :startTime) AND " +
            "(:endTime IS NULL OR a.triggeredAt <= :endTime) " +
            "ORDER BY a.triggeredAt DESC")
    Page<Alert> findAlerts(
            @Param("sensorId") Long sensorId,
            @Param("status") AlertStatus status,
            @Param("severity") AlertSeverity severity,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable);

    // Statistics
    @Query("SELECT a.severity, COUNT(a) FROM Alert a WHERE a.status = 'ACTIVE' GROUP BY a.severity")
    List<Object[]> countActiveAlertsBySeverity();

    @Query("SELECT DATE(a.triggeredAt), COUNT(a) FROM Alert a WHERE a.triggeredAt >= :since GROUP BY DATE(a.triggeredAt) ORDER BY DATE(a.triggeredAt)")
    List<Object[]> countAlertsByDay(@Param("since") LocalDateTime since);

    // Delete old resolved alerts
    @Query("DELETE FROM Alert a WHERE a.status = 'RESOLVED' AND a.resolvedAt < :before")
    void deleteOldResolvedAlerts(@Param("before") LocalDateTime before);

    // Find all alerts ordered by triggered date
    Page<Alert> findAllByOrderByTriggeredAtDesc(Pageable pageable);

    // Find alerts by time range (for reports)
    @Query("SELECT a FROM Alert a WHERE a.triggeredAt >= :startTime AND a.triggeredAt <= :endTime ORDER BY a.triggeredAt DESC")
    List<Alert> findByTimeRange(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Find alerts by sensor and time range as list
    List<Alert> findBySensorIdAndTriggeredAtBetweenOrderByTriggeredAtDesc(
            Long sensorId, LocalDateTime start, LocalDateTime end);
}
