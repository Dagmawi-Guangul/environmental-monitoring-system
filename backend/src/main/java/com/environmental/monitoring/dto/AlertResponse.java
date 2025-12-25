package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.Alert;
import com.environmental.monitoring.model.AlertSeverity;
import com.environmental.monitoring.model.AlertStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AlertResponse {

    private Long id;
    private Long sensorId;
    private String sensorName;
    private Long alertRuleId;
    private String alertRuleName;
    private String message;
    private AlertSeverity severity;
    private AlertStatus status;
    private String metricType;
    private BigDecimal actualValue;
    private BigDecimal thresholdValue;
    private LocalDateTime triggeredAt;
    private LocalDateTime acknowledgedAt;
    private String acknowledgedBy;
    private LocalDateTime resolvedAt;
    private String resolvedBy;
    private String resolutionNotes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Constructor from entity
    public AlertResponse(Alert alert) {
        this.id = alert.getId();
        this.sensorId = alert.getSensor() != null ? alert.getSensor().getId() : null;
        this.sensorName = alert.getSensor() != null ? alert.getSensor().getName() : null;
        this.alertRuleId = alert.getAlertRule() != null ? alert.getAlertRule().getId() : null;
        this.alertRuleName = alert.getAlertRule() != null ? alert.getAlertRule().getName() : null;
        this.message = alert.getMessage();
        this.severity = alert.getSeverity();
        this.status = alert.getStatus();
        this.metricType = alert.getMetricType();
        this.actualValue = alert.getActualValue();
        this.thresholdValue = alert.getThresholdValue();
        this.triggeredAt = alert.getTriggeredAt();
        this.acknowledgedAt = alert.getAcknowledgedAt();
        this.acknowledgedBy = alert.getAcknowledgedBy();
        this.resolvedAt = alert.getResolvedAt();
        this.resolvedBy = alert.getResolvedBy();
        this.resolutionNotes = alert.getResolutionNotes();
        this.createdAt = alert.getCreatedAt();
        this.updatedAt = alert.getUpdatedAt();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Long getAlertRuleId() {
        return alertRuleId;
    }

    public void setAlertRuleId(Long alertRuleId) {
        this.alertRuleId = alertRuleId;
    }

    public String getAlertRuleName() {
        return alertRuleName;
    }

    public void setAlertRuleName(String alertRuleName) {
        this.alertRuleName = alertRuleName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(AlertSeverity severity) {
        this.severity = severity;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public void setStatus(AlertStatus status) {
        this.status = status;
    }

    public String getMetricType() {
        return metricType;
    }

    public void setMetricType(String metricType) {
        this.metricType = metricType;
    }

    public BigDecimal getActualValue() {
        return actualValue;
    }

    public void setActualValue(BigDecimal actualValue) {
        this.actualValue = actualValue;
    }

    public BigDecimal getThresholdValue() {
        return thresholdValue;
    }

    public void setThresholdValue(BigDecimal thresholdValue) {
        this.thresholdValue = thresholdValue;
    }

    public LocalDateTime getTriggeredAt() {
        return triggeredAt;
    }

    public void setTriggeredAt(LocalDateTime triggeredAt) {
        this.triggeredAt = triggeredAt;
    }

    public LocalDateTime getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    public String getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public void setAcknowledgedBy(String acknowledgedBy) {
        this.acknowledgedBy = acknowledgedBy;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public String getResolvedBy() {
        return resolvedBy;
    }

    public void setResolvedBy(String resolvedBy) {
        this.resolvedBy = resolvedBy;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public void setResolutionNotes(String resolutionNotes) {
        this.resolutionNotes = resolutionNotes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
