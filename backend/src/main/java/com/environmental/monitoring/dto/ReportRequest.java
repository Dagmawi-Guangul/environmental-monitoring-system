package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.ReportFormat;
import com.environmental.monitoring.model.ReportType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Request DTO for generating reports
 */
public class ReportRequest {

    @NotBlank(message = "Report name is required")
    @Size(max = 200, message = "Report name must not exceed 200 characters")
    private String name;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    @NotNull(message = "Report type is required")
    private ReportType reportType;

    @NotNull(message = "Report format is required")
    private ReportFormat format;

    private Long sensorId;

    private List<Long> sensorIds;

    private LocalDateTime periodStart;

    private LocalDateTime periodEnd;

    private String metric;

    private List<String> metrics;

    private Boolean includeCharts = true;

    private Boolean includeStatistics = true;

    private Boolean includeRawData = false;

    private Boolean includeAlerts = true;

    private Integer maxDataPoints = 1000;

    // Constructors
    public ReportRequest() {
    }

    // Getters and Setters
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

    public ReportFormat getFormat() {
        return format;
    }

    public void setFormat(ReportFormat format) {
        this.format = format;
    }

    public Long getSensorId() {
        return sensorId;
    }

    public void setSensorId(Long sensorId) {
        this.sensorId = sensorId;
    }

    public List<Long> getSensorIds() {
        return sensorIds;
    }

    public void setSensorIds(List<Long> sensorIds) {
        this.sensorIds = sensorIds;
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

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public List<String> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<String> metrics) {
        this.metrics = metrics;
    }

    public Boolean getIncludeCharts() {
        return includeCharts;
    }

    public void setIncludeCharts(Boolean includeCharts) {
        this.includeCharts = includeCharts;
    }

    public Boolean getIncludeStatistics() {
        return includeStatistics;
    }

    public void setIncludeStatistics(Boolean includeStatistics) {
        this.includeStatistics = includeStatistics;
    }

    public Boolean getIncludeRawData() {
        return includeRawData;
    }

    public void setIncludeRawData(Boolean includeRawData) {
        this.includeRawData = includeRawData;
    }

    public Boolean getIncludeAlerts() {
        return includeAlerts;
    }

    public void setIncludeAlerts(Boolean includeAlerts) {
        this.includeAlerts = includeAlerts;
    }

    public Integer getMaxDataPoints() {
        return maxDataPoints;
    }

    public void setMaxDataPoints(Integer maxDataPoints) {
        this.maxDataPoints = maxDataPoints;
    }
}
