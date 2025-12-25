package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.AlertSeverity;
import com.environmental.monitoring.model.ComparisonOperator;
import com.environmental.monitoring.model.SensorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class AlertRuleRequest {

    @NotBlank(message = "Rule name is required")
    private String name;

    private String description;

    private Long sensorId;

    private SensorType sensorType;

    @NotBlank(message = "Metric type is required")
    private String metricType;

    @NotNull(message = "Comparison operator is required")
    private ComparisonOperator comparisonOperator;

    @NotNull(message = "Threshold value is required")
    private BigDecimal thresholdValue;

    private BigDecimal thresholdValueSecondary;

    @NotNull(message = "Severity is required")
    private AlertSeverity severity;

    private Integer cooldownMinutes = 15;

    private Integer consecutiveReadings = 1;

    private Boolean enabled = true;

    private String notificationEmail;

    private String notificationWebhook;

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

    public Long getSensorId() {
        return sensorId;
    }

    public void setSensorId(Long sensorId) {
        this.sensorId = sensorId;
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
}
