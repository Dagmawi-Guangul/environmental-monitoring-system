package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.SensorStatus;
import com.environmental.monitoring.model.SensorType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Schema(description = "Request payload for creating or updating a sensor")
public class SensorRequest {

    @Schema(description = "Unique name for the sensor", example = "Temperature Sensor A1", required = true)
    @NotBlank(message = "Sensor name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    private String name;

    @Schema(description = "Type of sensor", example = "TEMPERATURE", required = true)
    @NotNull(message = "Sensor type is required")
    private SensorType type;

    @Schema(description = "Optional description of the sensor", example = "Main building temperature sensor")
    private String description;

    @Schema(description = "ID of the location where sensor is installed", example = "1")
    private Long locationId;

    @Schema(description = "Latitude coordinate of the sensor", example = "40.7128")
    private BigDecimal locationLat;

    @Schema(description = "Longitude coordinate of the sensor", example = "-74.0060")
    private BigDecimal locationLng;

    @Schema(description = "Current operational status of the sensor", example = "ACTIVE", defaultValue = "ACTIVE")
    private SensorStatus status;

    @Schema(description = "Date when the sensor was installed", example = "2024-01-15")
    private LocalDate installationDate;

    @Schema(description = "Date of the last maintenance", example = "2024-06-15")
    private LocalDate lastMaintenance;

    @Schema(description = "Custom configuration options for the sensor")
    private Map<String, Object> configuration;

    // Constructors
    public SensorRequest() {
    }

    public SensorRequest(String name, SensorType type) {
        this.name = name;
        this.type = type;
    }

    // Getters and Setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public SensorType getType() {
        return type;
    }

    public void setType(SensorType type) {
        this.type = type;
    }

    public Long getLocationId() {
        return locationId;
    }

    public void setLocationId(Long locationId) {
        this.locationId = locationId;
    }

    public BigDecimal getLocationLat() {
        return locationLat;
    }

    public void setLocationLat(BigDecimal locationLat) {
        this.locationLat = locationLat;
    }

    public BigDecimal getLocationLng() {
        return locationLng;
    }

    public void setLocationLng(BigDecimal locationLng) {
        this.locationLng = locationLng;
    }

    public SensorStatus getStatus() {
        return status;
    }

    public void setStatus(SensorStatus status) {
        this.status = status;
    }

    public LocalDate getInstallationDate() {
        return installationDate;
    }

    public void setInstallationDate(LocalDate installationDate) {
        this.installationDate = installationDate;
    }

    public LocalDate getLastMaintenance() {
        return lastMaintenance;
    }

    public void setLastMaintenance(LocalDate lastMaintenance) {
        this.lastMaintenance = lastMaintenance;
    }

    public Map<String, Object> getConfiguration() {
        return configuration;
    }

    public void setConfiguration(Map<String, Object> configuration) {
        this.configuration = configuration;
    }
}
