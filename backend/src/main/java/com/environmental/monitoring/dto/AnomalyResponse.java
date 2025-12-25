package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.Anomaly;
import com.environmental.monitoring.model.AnomalyType;
import java.time.LocalDateTime;

public class AnomalyResponse {
    private Long id;
    private Long sensorId;
    private String sensorName;
    private String metric;
    private AnomalyType anomalyType;
    private Double actualValue;
    private Double expectedValue;
    private Double lowerBound;
    private Double upperBound;
    private Double zScore;
    private Double deviationPercent;
    private Double confidenceScore;
    private LocalDateTime detectedAt;
    private LocalDateTime dataTimestamp;
    private String description;
    private Boolean acknowledged;

    public static AnomalyResponse fromEntity(Anomaly anomaly) {
        AnomalyResponse response = new AnomalyResponse();
        response.setId(anomaly.getId());
        response.setSensorId(anomaly.getSensor().getId());
        response.setSensorName(anomaly.getSensor().getName());
        response.setMetric(anomaly.getMetric());
        response.setAnomalyType(anomaly.getAnomalyType());
        response.setActualValue(anomaly.getActualValue());
        response.setExpectedValue(anomaly.getExpectedValue());
        response.setLowerBound(anomaly.getLowerBound());
        response.setUpperBound(anomaly.getUpperBound());
        response.setZScore(anomaly.getZScore());
        response.setDeviationPercent(anomaly.getDeviationPercent());
        response.setConfidenceScore(anomaly.getConfidenceScore());
        response.setDetectedAt(anomaly.getDetectedAt());
        response.setDataTimestamp(anomaly.getDataTimestamp());
        response.setDescription(anomaly.getDescription());
        response.setAcknowledged(anomaly.getAcknowledged());
        return response;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSensorId() { return sensorId; }
    public void setSensorId(Long sensorId) { this.sensorId = sensorId; }

    public String getSensorName() { return sensorName; }
    public void setSensorName(String sensorName) { this.sensorName = sensorName; }

    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }

    public AnomalyType getAnomalyType() { return anomalyType; }
    public void setAnomalyType(AnomalyType anomalyType) { this.anomalyType = anomalyType; }

    public Double getActualValue() { return actualValue; }
    public void setActualValue(Double actualValue) { this.actualValue = actualValue; }

    public Double getExpectedValue() { return expectedValue; }
    public void setExpectedValue(Double expectedValue) { this.expectedValue = expectedValue; }

    public Double getLowerBound() { return lowerBound; }
    public void setLowerBound(Double lowerBound) { this.lowerBound = lowerBound; }

    public Double getUpperBound() { return upperBound; }
    public void setUpperBound(Double upperBound) { this.upperBound = upperBound; }

    public Double getZScore() { return zScore; }
    public void setZScore(Double zScore) { this.zScore = zScore; }

    public Double getDeviationPercent() { return deviationPercent; }
    public void setDeviationPercent(Double deviationPercent) { this.deviationPercent = deviationPercent; }

    public Double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }

    public LocalDateTime getDetectedAt() { return detectedAt; }
    public void setDetectedAt(LocalDateTime detectedAt) { this.detectedAt = detectedAt; }

    public LocalDateTime getDataTimestamp() { return dataTimestamp; }
    public void setDataTimestamp(LocalDateTime dataTimestamp) { this.dataTimestamp = dataTimestamp; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Boolean getAcknowledged() { return acknowledged; }
    public void setAcknowledged(Boolean acknowledged) { this.acknowledged = acknowledged; }
}
