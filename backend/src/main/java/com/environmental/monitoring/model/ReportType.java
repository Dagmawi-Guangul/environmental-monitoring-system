package com.environmental.monitoring.model;

/**
 * Enum representing different types of reports
 */
public enum ReportType {
    SENSOR_SUMMARY("Sensor Summary Report"),
    DATA_ANALYSIS("Data Analysis Report"),
    ALERT_SUMMARY("Alert Summary Report"),
    COMPLIANCE("Compliance Report"),
    PERFORMANCE("Performance Report"),
    CUSTOM("Custom Report");

    private final String displayName;

    ReportType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
