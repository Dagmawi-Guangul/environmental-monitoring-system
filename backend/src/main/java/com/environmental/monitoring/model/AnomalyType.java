package com.environmental.monitoring.model;

public enum AnomalyType {
    SPIKE,           // Sudden increase
    DROP,            // Sudden decrease
    OUTLIER_HIGH,    // Value above normal range
    OUTLIER_LOW,     // Value below normal range
    TREND_CHANGE,    // Significant trend deviation
    FLATLINE,        // No variation (sensor may be stuck)
    MISSING_DATA     // Gap in expected data
}
