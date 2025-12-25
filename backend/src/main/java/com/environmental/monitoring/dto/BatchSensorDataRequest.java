package com.environmental.monitoring.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public class BatchSensorDataRequest {

    // Optional: If provided, all readings are for this sensor
    private Long sensorId;

    private UUID sensorUuid;

    private String apiKey;

    @NotEmpty(message = "At least one data point is required")
    @Size(max = 1000, message = "Cannot submit more than 1000 readings at once")
    @Valid
    private List<SensorDataRequest> readings;

    // Constructors
    public BatchSensorDataRequest() {
    }

    public BatchSensorDataRequest(List<SensorDataRequest> readings) {
        this.readings = readings;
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

    public List<SensorDataRequest> getReadings() {
        return readings;
    }

    public void setReadings(List<SensorDataRequest> readings) {
        this.readings = readings;
    }
}
