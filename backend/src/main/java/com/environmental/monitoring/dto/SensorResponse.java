package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.Sensor;
import com.environmental.monitoring.model.SensorStatus;
import com.environmental.monitoring.model.SensorType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public class SensorResponse {

    private Long id;
    private UUID uuid;
    private String name;
    private SensorType type;
    private LocationSummary location;
    private BigDecimal locationLat;
    private BigDecimal locationLng;
    private SensorStatus status;
    private LocalDate installationDate;
    private LocalDate lastMaintenance;
    private LocalDateTime lastReadingAt;
    private Map<String, Object> configuration;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Nested class for location summary (avoids circular reference)
    public static class LocationSummary {
        private Long id;
        private String name;
        private String city;
        private String country;

        public LocationSummary() {
        }

        public LocationSummary(Long id, String name, String city, String country) {
            this.id = id;
            this.name = name;
            this.city = city;
            this.country = country;
        }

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

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }

        public String getCountry() {
            return country;
        }

        public void setCountry(String country) {
            this.country = country;
        }
    }

    // Constructors
    public SensorResponse() {
    }

    // Static factory method to convert from entity
    public static SensorResponse fromEntity(Sensor sensor) {
        SensorResponse response = new SensorResponse();
        response.setId(sensor.getId());
        response.setUuid(sensor.getUuid());
        response.setName(sensor.getName());
        response.setType(sensor.getType());
        response.setLocationLat(sensor.getLocationLat());
        response.setLocationLng(sensor.getLocationLng());
        response.setStatus(sensor.getStatus());
        response.setInstallationDate(sensor.getInstallationDate());
        response.setLastMaintenance(sensor.getLastMaintenance());
        response.setLastReadingAt(sensor.getLastReadingAt());
        response.setConfiguration(sensor.getConfiguration());
        response.setCreatedAt(sensor.getCreatedAt());
        response.setUpdatedAt(sensor.getUpdatedAt());

        if (sensor.getLocation() != null) {
            LocationSummary locationSummary = new LocationSummary(
                    sensor.getLocation().getId(),
                    sensor.getLocation().getName(),
                    sensor.getLocation().getCity(),
                    sensor.getLocation().getCountry()
            );
            response.setLocation(locationSummary);
        }

        return response;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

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

    public LocationSummary getLocation() {
        return location;
    }

    public void setLocation(LocationSummary location) {
        this.location = location;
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

    public LocalDateTime getLastReadingAt() {
        return lastReadingAt;
    }

    public void setLastReadingAt(LocalDateTime lastReadingAt) {
        this.lastReadingAt = lastReadingAt;
    }

    public Map<String, Object> getConfiguration() {
        return configuration;
    }

    public void setConfiguration(Map<String, Object> configuration) {
        this.configuration = configuration;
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
}
