package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.SensorData;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public class SensorDataResponse {

    private Long id;
    private Long sensorId;
    private UUID sensorUuid;
    private String sensorName;
    private LocalDateTime timestamp;
    private String metric;
    private BigDecimal value;
    private String unit;
    private BigDecimal dataQualityScore;
    private BigDecimal rawValue;
    private BigDecimal processedValue;
    private Map<String, Object> metadata;
    private LocalDateTime createdAt;

    // Constructors
    public SensorDataResponse() {
    }

    // Factory method to create from entity
    public static SensorDataResponse fromEntity(SensorData sensorData) {
        SensorDataResponse response = new SensorDataResponse();
        response.setId(sensorData.getId());
        response.setSensorId(sensorData.getSensor().getId());
        response.setSensorUuid(sensorData.getSensor().getUuid());
        response.setSensorName(sensorData.getSensor().getName());
        response.setTimestamp(sensorData.getTimestamp());
        response.setMetric(sensorData.getMetric());
        response.setValue(sensorData.getValue());
        response.setUnit(sensorData.getUnit());
        response.setDataQualityScore(sensorData.getDataQualityScore());
        response.setRawValue(sensorData.getRawValue());
        response.setProcessedValue(sensorData.getProcessedValue());
        response.setMetadata(sensorData.getMetadata());
        response.setCreatedAt(sensorData.getCreatedAt());
        return response;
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

    public UUID getSensorUuid() {
        return sensorUuid;
    }

    public void setSensorUuid(UUID sensorUuid) {
        this.sensorUuid = sensorUuid;
    }

    public String getSensorName() {
        return sensorName;
    }

    public void setSensorName(String sensorName) {
        this.sensorName = sensorName;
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

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
