package com.environmental.monitoring.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "alert_rules", indexes = {
    @Index(name = "idx_alert_rule_sensor", columnList = "sensor_id"),
    @Index(name = "idx_alert_rule_enabled", columnList = "enabled"),
    @Index(name = "idx_alert_rule_metric", columnList = "metric_type")
})
public class AlertRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Rule name is required")
    @Column(nullable = false, length = 255)
    private String name;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sensor_id")
    private Sensor sensor;

    @Enumerated(EnumType.STRING)
    @Column(name = "sensor_type", length = 50)
    private SensorType sensorType;

    @NotBlank(message = "Metric type is required")
    @Column(name = "metric_type", nullable = false, length = 50)
    private String metricType;

    @NotNull(message = "Comparison operator is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "comparison_operator", nullable = false, length = 30)
    private ComparisonOperator comparisonOperator;

    @NotNull(message = "Threshold value is required")
    @Column(name = "threshold_value", nullable = false, precision = 15, scale = 6)
    private BigDecimal thresholdValue;

    @Column(name = "threshold_value_secondary", precision = 15, scale = 6)
    private BigDecimal thresholdValueSecondary;

    @NotNull(message = "Severity is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertSeverity severity;

    @Column(name = "cooldown_minutes")
    private Integer cooldownMinutes = 15;

    @Column(name = "consecutive_readings")
    private Integer consecutiveReadings = 1;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(name = "notification_email")
    private String notificationEmail;

    @Column(name = "notification_webhook", length = 500)
    private String notificationWebhook;

    @Column(name = "last_triggered_at")
    private LocalDateTime lastTriggeredAt;

    @Column(name = "trigger_count")
    private Integer triggerCount = 0;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "created_by")
    private String createdBy;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Constructors
    public AlertRule() {
    }

    public AlertRule(String name, String metricType, ComparisonOperator operator,
                     BigDecimal threshold, AlertSeverity severity) {
        this.name = name;
        this.metricType = metricType;
        this.comparisonOperator = operator;
        this.thresholdValue = threshold;
        this.severity = severity;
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

    public Sensor getSensor() {
        return sensor;
    }

    public void setSensor(Sensor sensor) {
        this.sensor = sensor;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    // Helper method to check if the rule matches a sensor reading
    public boolean evaluate(BigDecimal value) {
        if (value == null || thresholdValue == null) {
            return false;
        }

        int comparison = value.compareTo(thresholdValue);

        return switch (comparisonOperator) {
            case GREATER_THAN -> comparison > 0;
            case GREATER_THAN_OR_EQUAL -> comparison >= 0;
            case LESS_THAN -> comparison < 0;
            case LESS_THAN_OR_EQUAL -> comparison <= 0;
            case EQUAL -> comparison == 0;
            case NOT_EQUAL -> comparison != 0;
        };
    }

    // Check if cooldown has passed since last trigger
    public boolean isCooldownExpired() {
        if (lastTriggeredAt == null || cooldownMinutes == null) {
            return true;
        }
        return LocalDateTime.now().isAfter(lastTriggeredAt.plusMinutes(cooldownMinutes));
    }

    // Record a trigger
    public void recordTrigger() {
        this.lastTriggeredAt = LocalDateTime.now();
        this.triggerCount = (this.triggerCount == null ? 0 : this.triggerCount) + 1;
    }
}
