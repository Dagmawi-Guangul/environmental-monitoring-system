package com.environmental.monitoring.model;

/**
 * Enum representing aggregation period types
 */
public enum PeriodType {
    HOURLY("Hourly", 60),        // 60 minutes
    DAILY("Daily", 1440),        // 24 hours * 60 minutes
    WEEKLY("Weekly", 10080),     // 7 days * 24 hours * 60 minutes
    MONTHLY("Monthly", 43200);   // ~30 days * 24 hours * 60 minutes

    private final String displayName;
    private final int minutesInPeriod;

    PeriodType(String displayName, int minutesInPeriod) {
        this.displayName = displayName;
        this.minutesInPeriod = minutesInPeriod;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getMinutesInPeriod() {
        return minutesInPeriod;
    }
}
