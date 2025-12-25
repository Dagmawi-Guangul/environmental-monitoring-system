package com.environmental.monitoring.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "sensor_data", indexes = {
    @Index(name = "idx_sensor_data_sensor_timestamp", columnList = "sensor_id, recorded_at DESC"),
    @Index(name = "idx_sensor_data_metric", columnList = "metric"),
    @Index(name = "idx_sensor_data_timestamp", columnList = "recorded_at DESC")
})
public class SensorData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sensor_id", nullable = false)
    @NotNull(message = "Sensor is required")
    private Sensor sensor;

    @Column(name = "recorded_at", nullable = false)
    @NotNull(message = "Timestamp is required")
    private LocalDateTime timestamp;

    @Column(length = 50, nullable = false)
    @NotBlank(message = "Metric is required")
    @Size(max = 50, message = "Metric must not exceed 50 characters")
    private String metric;

    @Column(name = "sensor_value", precision = 15, scale = 4, nullable = false)
    @NotNull(message = "Value is required")
    private BigDecimal value;

    @Column(length = 20, nullable = false)
    @NotBlank(message = "Unit is required")
    @Size(max = 20, message = "Unit must not exceed 20 characters")
    private String unit;

    @Column(name = "data_quality_score", precision = 3, scale = 2)
    @DecimalMin(value = "0.0", message = "Quality score must be at least 0")
    @DecimalMax(value = "1.0", message = "Quality score must not exceed 1")
    private BigDecimal dataQualityScore = BigDecimal.ONE;

    @Column(name = "raw_value", precision = 15, scale = 4)
    private BigDecimal rawValue;

    @Column(name = "processed_value", precision = 15, scale = 4)
    private BigDecimal processedValue;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata_json")
    private Map<String, Object> metadata;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
        if (dataQualityScore == null) {
            dataQualityScore = BigDecimal.ONE;
        }
    }

    // Constructors
    public SensorData() {
    }

    public SensorData(Sensor sensor, String metric, BigDecimal value, String unit) {
        this.sensor = sensor;
        this.metric = metric;
        this.value = value;
        this.unit = unit;
        this.timestamp = LocalDateTime.now();
    }

    public SensorData(Sensor sensor, String metric, BigDecimal value, String unit, LocalDateTime timestamp) {
        this.sensor = sensor;
        this.metric = metric;
        this.value = value;
        this.unit = unit;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Sensor getSensor() {
        return sensor;
    }

    public void setSensor(Sensor sensor) {
        this.sensor = sensor;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getDataQualityScore() {
        return dataQualityScore;
    }

    public void setDataQualityScore(BigDecimal dataQualityScore) {
        this.dataQualityScore = dataQualityScore;
    }

    public BigDecimal getRawValue() {
        return rawValue;
    }

    public void setRawValue(BigDecimal rawValue) {
        this.rawValue = rawValue;
    }

    public BigDecimal getProcessedValue() {
        return processedValue;
    }

    public void setProcessedValue(BigDecimal processedValue) {
        this.processedValue = processedValue;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Alias getters for compatibility with different naming conventions
    public LocalDateTime getRecordedAt() {
        return timestamp;
    }

    public String getMetricType() {
        return metric;
    }

    public BigDecimal getQualityScore() {
        return dataQualityScore;
    }
}
