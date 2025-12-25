package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.AlertRule;
import com.environmental.monitoring.model.AlertSeverity;
import com.environmental.monitoring.model.ComparisonOperator;
import com.environmental.monitoring.model.SensorType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AlertRuleResponse {

    private Long id;
    private String name;
    private String description;
    private Long sensorId;
    private String sensorName;
    private SensorType sensorType;
    private String metricType;
    private ComparisonOperator comparisonOperator;
    private BigDecimal thresholdValue;
    private BigDecimal thresholdValueSecondary;
    private AlertSeverity severity;
    private Integer cooldownMinutes;
    private Integer consecutiveReadings;
    private Boolean enabled;
    private String notificationEmail;
    private String notificationWebhook;
    private LocalDateTime lastTriggeredAt;
    private Integer triggerCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;

    // Constructor from entity
    public AlertRuleResponse(AlertRule rule) {
        this.id = rule.getId();
        this.name = rule.getName();
        this.description = rule.getDescription();
        this.sensorId = rule.getSensor() != null ? rule.getSensor().getId() : null;
        this.sensorName = rule.getSensor() != null ? rule.getSensor().getName() : null;
        this.sensorType = rule.getSensorType();
        this.metricType = rule.getMetricType();
        this.comparisonOperator = rule.getComparisonOperator();
        this.thresholdValue = rule.getThresholdValue();
        this.thresholdValueSecondary = rule.getThresholdValueSecondary();
        this.severity = rule.getSeverity();
        this.cooldownMinutes = rule.getCooldownMinutes();
        this.consecutiveReadings = rule.getConsecutiveReadings();
        this.enabled = rule.getEnabled();
        this.notificationEmail = rule.getNotificationEmail();
        this.notificationWebhook = rule.getNotificationWebhook();
        this.lastTriggeredAt = rule.getLastTriggeredAt();
        this.triggerCount = rule.getTriggerCount();
        this.createdAt = rule.getCreatedAt();
        this.updatedAt = rule.getUpdatedAt();
        this.createdBy = rule.getCreatedBy();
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

    public SensorType getSensorType() {
        return sensorType;
    }

    public void setSensorType(SensorType sensorType) {
        this.sensorType = sensorType;
    }

    public String getMetricType() {
        return metricType;
    }

    public void setMetricType(String metricType) {
        this.metricType = metricType;
    }

    public ComparisonOperator getComparisonOperator() {
        return comparisonOperator;
    }

    public void setComparisonOperator(ComparisonOperator comparisonOperator) {
        this.comparisonOperator = comparisonOperator;
    }

    public BigDecimal getThresholdValue() {
        return thresholdValue;
    }

    public void setThresholdValue(BigDecimal thresholdValue) {
        this.thresholdValue = thresholdValue;
    }

    public BigDecimal getThresholdValueSecondary() {
        return thresholdValueSecondary;
    }

    public void setThresholdValueSecondary(BigDecimal thresholdValueSecondary) {
        this.thresholdValueSecondary = thresholdValueSecondary;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(AlertSeverity severity) {
        this.severity = severity;
    }

    public Integer getCooldownMinutes() {
        return cooldownMinutes;
    }

    public void setCooldownMinutes(Integer cooldownMinutes) {
        this.cooldownMinutes = cooldownMinutes;
    }

    public Integer getConsecutiveReadings() {
        return consecutiveReadings;
    }

    public void setConsecutiveReadings(Integer consecutiveReadings) {
        this.consecutiveReadings = consecutiveReadings;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public String getNotificationEmail() {
        return notificationEmail;
    }

    public void setNotificationEmail(String notificationEmail) {
        this.notificationEmail = notificationEmail;
    }

    public String getNotificationWebhook() {
        return notificationWebhook;
    }

    public void setNotificationWebhook(String notificationWebhook) {
        this.notificationWebhook = notificationWebhook;
    }

    public LocalDateTime getLastTriggeredAt() {
        return lastTriggeredAt;
    }

    public void setLastTriggeredAt(LocalDateTime lastTriggeredAt) {
        this.lastTriggeredAt = lastTriggeredAt;
    }

    public Integer getTriggerCount() {
        return triggerCount;
    }

    public void setTriggerCount(Integer triggerCount) {
        this.triggerCount = triggerCount;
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

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }
}
