package com.environmental.monitoring.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class SensorDataMessage {

    private Long sensorId;
    private String sensorUuid;
    private String sensorName;
    private String metric;
    private BigDecimal value;
    private String unit;
    private BigDecimal dataQualityScore;
    private LocalDateTime timestamp;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String locationName;
    private String sensorType;
    private String sensorStatus;

    public SensorDataMessage() {
    }

    public SensorDataMessage(Long sensorId, String sensorUuid, String sensorName,
                             String metric, BigDecimal value, String unit,
                             LocalDateTime timestamp) {
        this.sensorId = sensorId;
        this.sensorUuid = sensorUuid;
        this.sensorName = sensorName;
        this.metric = metric;
        this.value = value;
        this.unit = unit;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public Long getSensorId() {
        return sensorId;
    }

    public void setSensorId(Long sensorId) {
        this.sensorId = sensorId;
    }

    public String getSensorUuid() {
        return sensorUuid;
    }

    public void setSensorUuid(String sensorUuid) {
        this.sensorUuid = sensorUuid;
    }

    public String getSensorName() {
        return sensorName;
    }

    public void setSensorName(String sensorName) {
        this.sensorName = sensorName;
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

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public String getSensorType() {
        return sensorType;
    }

    public void setSensorType(String sensorType) {
        this.sensorType = sensorType;
    }

    public String getSensorStatus() {
        return sensorStatus;
    }

    public void setSensorStatus(String sensorStatus) {
        this.sensorStatus = sensorStatus;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final SensorDataMessage message = new SensorDataMessage();

        public Builder sensorId(Long sensorId) {
            message.sensorId = sensorId;
            return this;
        }

        public Builder sensorUuid(String sensorUuid) {
            message.sensorUuid = sensorUuid;
            return this;
        }

        public Builder sensorName(String sensorName) {
            message.sensorName = sensorName;
            return this;
        }

        public Builder metric(String metric) {
            message.metric = metric;
            return this;
        }

        public Builder value(BigDecimal value) {
            message.value = value;
            return this;
        }

        public Builder unit(String unit) {
            message.unit = unit;
            return this;
        }

        public Builder dataQualityScore(BigDecimal dataQualityScore) {
            message.dataQualityScore = dataQualityScore;
            return this;
        }

        public Builder timestamp(LocalDateTime timestamp) {
            message.timestamp = timestamp;
            return this;
        }

        public Builder latitude(BigDecimal latitude) {
            message.latitude = latitude;
            return this;
        }

        public Builder longitude(BigDecimal longitude) {
            message.longitude = longitude;
            return this;
        }

        public Builder locationName(String locationName) {
            message.locationName = locationName;
            return this;
        }

        public Builder sensorType(String sensorType) {
            message.sensorType = sensorType;
            return this;
        }

        public Builder sensorStatus(String sensorStatus) {
            message.sensorStatus = sensorStatus;
            return this;
        }

        public SensorDataMessage build() {
            return message;
        }
    }
}
