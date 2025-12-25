package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.Report;
import com.environmental.monitoring.model.ReportFormat;
import com.environmental.monitoring.model.ReportStatus;
import com.environmental.monitoring.model.ReportType;

import java.time.LocalDateTime;

/**
 * Response DTO for report details
 */
public class ReportResponse {

    private Long id;
    private String name;
    private String description;
    private ReportType reportType;
    private String reportTypeDisplay;
    private ReportFormat format;
    private String formatDisplay;
    private ReportStatus status;
    private String statusDisplay;
    private Long sensorId;
    private String sensorName;
    private LocalDateTime periodStart;
    private LocalDateTime periodEnd;
    private Long fileSize;
    private String fileSizeFormatted;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private LocalDateTime expiresAt;
    private Integer downloadCount;
    private LocalDateTime lastDownloadedAt;
    private Boolean downloadable;
    private String errorMessage;
    private String downloadUrl;

    // Constructors
    public ReportResponse() {
    }

    // Static factory method
    public static ReportResponse fromEntity(Report entity) {
        ReportResponse response = new ReportResponse();
        response.setId(entity.getId());
        response.setName(entity.getName());
        response.setDescription(entity.getDescription());
        response.setReportType(entity.getReportType());
        response.setReportTypeDisplay(entity.getReportType().getDisplayName());
        response.setFormat(entity.getFormat());
        response.setFormatDisplay(entity.getFormat().name());
        response.setStatus(entity.getStatus());
        response.setStatusDisplay(entity.getStatus().getDisplayName());

        if (entity.getSensor() != null) {
            response.setSensorId(entity.getSensor().getId());
            response.setSensorName(entity.getSensor().getName());
        }

        response.setPeriodStart(entity.getPeriodStart());
        response.setPeriodEnd(entity.getPeriodEnd());
        response.setFileSize(entity.getFileSize());
        response.setFileSizeFormatted(formatFileSize(entity.getFileSize()));
        response.setCreatedBy(entity.getCreatedBy());
        response.setCreatedAt(entity.getCreatedAt());
        response.setCompletedAt(entity.getCompletedAt());
        response.setExpiresAt(entity.getExpiresAt());
        response.setDownloadCount(entity.getDownloadCount());
        response.setLastDownloadedAt(entity.getLastDownloadedAt());
        response.setDownloadable(entity.isDownloadable());
        response.setErrorMessage(entity.getErrorMessage());

        if (entity.isDownloadable()) {
            response.setDownloadUrl("/api/v1/reports/" + entity.getId() + "/download");
        }

        return response;
    }

    private static String formatFileSize(Long bytes) {
        if (bytes == null || bytes == 0) {
            return "0 B";
        }
        String[] units = {"B", "KB", "MB", "GB"};
        int unitIndex = 0;
        double size = bytes;

        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }

        return String.format("%.1f %s", size, units[unitIndex]);
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ReportType getReportType() {
        return reportType;
    }

    public void setReportType(ReportType reportType) {
        this.reportType = reportType;
    }

    public String getReportTypeDisplay() {
        return reportTypeDisplay;
    }

    public void setReportTypeDisplay(String reportTypeDisplay) {
        this.reportTypeDisplay = reportTypeDisplay;
    }

    public ReportFormat getFormat() {
        return format;
    }

    public void setFormat(ReportFormat format) {
        this.format = format;
    }

    public String getFormatDisplay() {
        return formatDisplay;
    }

    public void setFormatDisplay(String formatDisplay) {
        this.formatDisplay = formatDisplay;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    public String getStatusDisplay() {
        return statusDisplay;
    }

    public void setStatusDisplay(String statusDisplay) {
        this.statusDisplay = statusDisplay;
    }

    public Long getSensorId() {
        return sensorId;
    }

    public void setSensorId(Long sensorId) {
        this.sensorId = sensorId;
    }

    public String getSensorName() {
        return sensorName;
    }

    public void setSensorName(String sensorName) {
        this.sensorName = sensorName;
    }

    public LocalDateTime getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDateTime periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDateTime getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDateTime periodEnd) {
        this.periodEnd = periodEnd;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileSizeFormatted() {
        return fileSizeFormatted;
    }

    public void setFileSizeFormatted(String fileSizeFormatted) {
        this.fileSizeFormatted = fileSizeFormatted;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Integer getDownloadCount() {
        return downloadCount;
    }

    public void setDownloadCount(Integer downloadCount) {
        this.downloadCount = downloadCount;
    }

    public LocalDateTime getLastDownloadedAt() {
        return lastDownloadedAt;
    }

    public void setLastDownloadedAt(LocalDateTime lastDownloadedAt) {
        this.lastDownloadedAt = lastDownloadedAt;
    }

    public Boolean getDownloadable() {
        return downloadable;
    }

    public void setDownloadable(Boolean downloadable) {
        this.downloadable = downloadable;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }
}
