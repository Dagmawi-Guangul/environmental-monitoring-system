package com.environmental.monitoring.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Request payload for submitting sensor data readings")
public class SensorDataRequest {

    @Schema(description = "Sensor ID (use sensorId, sensorUuid, or apiKey)", example = "1")
    private Long sensorId;

    @Schema(description = "Sensor UUID (alternative to sensorId)", example = "550e8400-e29b-41d4-a716-446655440000")
    private UUID sensorUuid;

    @Schema(description = "API key for sensor authentication (alternative to sensorId/UUID)")
    private String apiKey;

    @Schema(description = "Timestamp of the reading (defaults to current time)", example = "2024-01-15T10:30:00")
    @JsonAlias({"recordedAt", "time"})
    private LocalDateTime timestamp;

    @Schema(description = "Type of metric being measured", example = "temperature", required = true)
    @NotBlank(message = "Metric is required")
    @Size(max = 50, message = "Metric must not exceed 50 characters")
    @JsonAlias("metricType")
    private String metric;

    @Schema(description = "Measured value", example = "25.5", required = true)
    @NotNull(message = "Value is required")
    @JsonAlias("sensorValue")
    private BigDecimal value;

    @Schema(description = "Unit of measurement", example = "celsius", required = true)
    @NotBlank(message = "Unit is required")
    @Size(max = 20, message = "Unit must not exceed 20 characters")
    private String unit;

    @Schema(description = "Data quality score (0.0 to 1.0)", example = "0.95")
    @DecimalMin(value = "0.0", message = "Quality score must be at least 0")
    @DecimalMax(value = "1.0", message = "Quality score must not exceed 1")
    @JsonAlias("quality")
    private BigDecimal dataQualityScore;

    @Schema(description = "Raw sensor value before processing")
    private BigDecimal rawValue;

    @Schema(description = "Processed sensor value after calibration")
    private BigDecimal processedValue;

    @Schema(description = "Additional metadata for the reading")
    private Map<String, Object> metadata;

    // Constructors
    public SensorDataRequest() {
    }

    public SensorDataRequest(Long sensorId, String metric, BigDecimal value, String unit) {
        this.sensorId = sensorId;
        this.metric = metric;
        this.value = value;
        this.unit = unit;
    }

    // Getters and Setters
    public Long getSensorId() {
        return sensorId;
    }

    public void setSensorId(Long sensorId) {
        this.sensorId = sensorId;
    }

    public UUID getSensorUuid() {
        return sensorUuid;
    }

    public void setSensorUuid(UUID sensorUuid) {
        this.sensorUuid = sensorUuid;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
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

    // Helper method to check if any sensor identifier is provided
    public boolean hasSensorIdentifier() {
        return sensorId != null || sensorUuid != null || (apiKey != null && !apiKey.isBlank());
    }

    // Alias setters for compatibility
    public void setMetricType(String metricType) {
        this.metric = metricType;
    }

    public void setSensorValue(Double sensorValue) {
        this.value = sensorValue != null ? BigDecimal.valueOf(sensorValue) : null;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.timestamp = recordedAt;
    }

    public void setQuality(Integer quality) {
        this.dataQualityScore = quality != null ? BigDecimal.valueOf(quality / 100.0) : null;
    }
}
