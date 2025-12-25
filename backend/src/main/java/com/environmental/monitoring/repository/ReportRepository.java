package com.environmental.monitoring.repository;

import com.environmental.monitoring.model.Report;
import com.environmental.monitoring.model.ReportFormat;
import com.environmental.monitoring.model.ReportStatus;
import com.environmental.monitoring.model.ReportType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {

    // Find by status
    Page<Report> findByStatusOrderByCreatedAtDesc(ReportStatus status, Pageable pageable);

    List<Report> findByStatus(ReportStatus status);

    // Find by report type
    Page<Report> findByReportTypeOrderByCreatedAtDesc(ReportType reportType, Pageable pageable);

    // Find by format
    Page<Report> findByFormatOrderByCreatedAtDesc(ReportFormat format, Pageable pageable);

    // Find by creator
    Page<Report> findByCreatedByOrderByCreatedAtDesc(String createdBy, Pageable pageable);

    // Find by sensor
    Page<Report> findBySensorIdOrderByCreatedAtDesc(Long sensorId, Pageable pageable);

    // Combined filters
    @Query("SELECT r FROM Report r WHERE " +
           "(:status IS NULL OR r.status = :status) AND " +
           "(:reportType IS NULL OR r.reportType = :reportType) AND " +
           "(:createdBy IS NULL OR r.createdBy = :createdBy) AND " +
           "(:sensorId IS NULL OR r.sensor.id = :sensorId) " +
           "ORDER BY r.createdAt DESC")
    Page<Report> findWithFilters(
            @Param("status") ReportStatus status,
            @Param("reportType") ReportType reportType,
            @Param("createdBy") String createdBy,
            @Param("sensorId") Long sensorId,
            Pageable pageable);

    // Find expired reports
    @Query("SELECT r FROM Report r WHERE r.status = 'COMPLETED' AND r.expiresAt < :now")
    List<Report> findExpiredReports(@Param("now") LocalDateTime now);

    // Find reports by time range
    @Query("SELECT r FROM Report r WHERE r.createdAt >= :startTime AND r.createdAt <= :endTime ORDER BY r.createdAt DESC")
    List<Report> findByTimeRange(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Find recent reports
    Page<Report> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // Find by status and type
    List<Report> findByStatusAndReportType(ReportStatus status, ReportType reportType);

    // Count by status
    long countByStatus(ReportStatus status);

    // Count by report type
    long countByReportType(ReportType reportType);

    // Count by creator
    long countByCreatedBy(String createdBy);

    // Find pending reports older than specified time (stale reports)
    @Query("SELECT r FROM Report r WHERE r.status = 'PENDING' AND r.createdAt < :cutoff")
    List<Report> findStaleReports(@Param("cutoff") LocalDateTime cutoff);

    // Find generating reports (for recovery)
    List<Report> findByStatusIn(List<ReportStatus> statuses);

    // Delete expired reports
    @Modifying
    @Query("DELETE FROM Report r WHERE r.status = 'EXPIRED'")
    int deleteExpiredReports();

    // Update status for expired reports
    @Modifying
    @Query("UPDATE Report r SET r.status = 'EXPIRED' WHERE r.status = 'COMPLETED' AND r.expiresAt < :now")
    int markExpiredReports(@Param("now") LocalDateTime now);

    // Get report statistics
    @Query("SELECT r.status, COUNT(r) FROM Report r GROUP BY r.status")
    List<Object[]> getReportCountsByStatus();

    @Query("SELECT r.reportType, COUNT(r) FROM Report r GROUP BY r.reportType")
    List<Object[]> getReportCountsByType();

    // Find downloadable reports for a user
    @Query("SELECT r FROM Report r WHERE r.createdBy = :username " +
           "AND r.status = 'COMPLETED' AND r.expiresAt > :now " +
           "ORDER BY r.createdAt DESC")
    List<Report> findDownloadableReportsByUser(
            @Param("username") String username,
            @Param("now") LocalDateTime now);

    // Get total file size for storage management
    @Query("SELECT COALESCE(SUM(r.fileSize), 0) FROM Report r WHERE r.status = 'COMPLETED'")
    Long getTotalStorageUsed();

    // Find most downloaded reports
    @Query("SELECT r FROM Report r WHERE r.status = 'COMPLETED' ORDER BY r.downloadCount DESC")
    Page<Report> findMostDownloaded(Pageable pageable);
}
