package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.PeriodType;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Request DTO for triggering manual aggregation
 */
public class AggregationRequest {

    @NotNull(message = "Sensor ID is required")
    private Long sensorId;

    private String metric;

    @NotNull(message = "Period type is required")
    private PeriodType periodType;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    // Constructors
    public AggregationRequest() {
    }

    public AggregationRequest(Long sensorId, PeriodType periodType) {
        this.sensorId = sensorId;
        this.periodType = periodType;
    }

    // Getters and Setters
    public Long getSensorId() {
        return sensorId;
    }

    public void setSensorId(Long sensorId) {
        this.sensorId = sensorId;
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public PeriodType getPeriodType() {
        return periodType;
    }

    public void setPeriodType(PeriodType periodType) {
        this.periodType = periodType;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }
}
